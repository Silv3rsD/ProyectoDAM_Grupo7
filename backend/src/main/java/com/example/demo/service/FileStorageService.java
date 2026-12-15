package com.example.demo.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/**
 * Guarda y lee archivos en una carpeta local del servidor (fuera de recursos estáticos).
 * Solo admite PDF, JPG y PNG, comprobando extensión, tipo declarado y firma del contenido.
 */
@Service
public class FileStorageService {

	private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

	private static final long MAX_BYTES = 10L * 1024 * 1024;
	private static final Pattern KEY = Pattern
			.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");

	/** Resultado de guardar un archivo: lo que hay que registrar en la tabla documents. */
	public record StoredFile(String storageKey, String originalFilename, String contentType, long size,
			String sha256) {
	}

	private final Path root;

	public FileStorageService(@Value("${app.storage.root}") String rootDir) {
		this.root = Paths.get(rootDir).toAbsolutePath().normalize();
		try {
			Files.createDirectories(root);
		} catch (IOException e) {
			throw new IllegalStateException("No se puede crear la carpeta de almacenamiento: " + root, e);
		}
		log.info("Carpeta de almacenamiento de archivos: {}", root);
	}

	/** Valida y guarda el archivo en disco con un nombre interno UUID. */
	public StoredFile store(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw bad("El archivo está vacío");
		}
		if (file.getSize() > MAX_BYTES) {
			throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "El archivo supera los 10 MB");
		}

		String original = cleanFilename(file.getOriginalFilename());
		String detected = detectType(file);
		if (detected == null) {
			throw bad("Tipo de archivo no permitido (solo PDF, JPG o PNG)");
		}
		if (!extensionMatches(extensionOf(original), detected)) {
			throw bad("La extensión del archivo no coincide con su contenido");
		}
		String declared = normalizeDeclared(file.getContentType());
		if (declared != null && !declared.equals(detected)) {
			throw bad("El tipo declarado no coincide con el contenido del archivo");
		}

		String key = UUID.randomUUID().toString();
		Path target = resolve(key);
		MessageDigest sha = newSha256();
		try (InputStream in = file.getInputStream(); DigestInputStream din = new DigestInputStream(in, sha)) {
			Files.copy(din, target);
		} catch (IOException e) {
			delete(key);
			log.error("Error guardando archivo", e);
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar el archivo");
		}

		return new StoredFile(key, original, detected, file.getSize(), HexFormat.of().formatHex(sha.digest()));
	}

	/** Devuelve la ruta del archivo guardado (solo para uso interno del backend). */
	public Path load(String storageKey) {
		Path path = resolve(storageKey);
		if (!Files.isRegularFile(path)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Archivo no encontrado");
		}
		return path;
	}

	/** Borra el archivo si existe. No lanza error: se usa para limpiar huérfanos. */
	public void delete(String storageKey) {
		try {
			Files.deleteIfExists(resolve(storageKey));
		} catch (IOException | RuntimeException e) {
			log.warn("No se pudo borrar el archivo {}", storageKey, e);
		}
	}

	/** Convierte la clave en ruta y comprueba que no se sale de la carpeta raíz. */
	private Path resolve(String key) {
		if (key == null || !KEY.matcher(key).matches()) {
			throw bad("Identificador de archivo inválido");
		}
		Path path = root.resolve(key).normalize();
		if (!path.startsWith(root)) {
			throw bad("Ruta de archivo inválida");
		}
		return path;
	}

	/** Detecta el tipo real mirando los primeros bytes del archivo. */
	private String detectType(MultipartFile file) {
		byte[] h = new byte[8];
		int n;
		try (InputStream in = file.getInputStream()) {
			n = in.readNBytes(h, 0, h.length);
		} catch (IOException e) {
			throw bad("No se pudo leer el archivo");
		}
		if (n >= 5 && h[0] == '%' && h[1] == 'P' && h[2] == 'D' && h[3] == 'F' && h[4] == '-') {
			return "application/pdf";
		}
		if (n >= 3 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) {
			return "image/jpeg";
		}
		if (n >= 8 && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G' && h[4] == 0x0D
				&& h[5] == 0x0A && h[6] == 0x1A && h[7] == 0x0A) {
			return "image/png";
		}
		return null;
	}

	private static String normalizeDeclared(String declared) {
		if (declared == null || declared.isBlank()) {
			return null;
		}
		String type = declared.split(";")[0].trim().toLowerCase(Locale.ROOT);
		if (type.equals("application/octet-stream")) {
			return null;
		}
		return type.equals("image/jpg") ? "image/jpeg" : type;
	}

	private static boolean extensionMatches(String ext, String type) {
		return switch (type) {
			case "application/pdf" -> ext.equals("pdf");
			case "image/jpeg" -> ext.equals("jpg") || ext.equals("jpeg");
			case "image/png" -> ext.equals("png");
			default -> false;
		};
	}

	private static String extensionOf(String name) {
		int dot = name.lastIndexOf('.');
		return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
	}

	/** Quita rutas y caracteres de control del nombre original */
	private static String cleanFilename(String raw) {
		String name = raw == null ? "" : raw;
		int cut = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
		if (cut >= 0) {
			name = name.substring(cut + 1);
		}
		name = name.replaceAll("\\p{Cntrl}", "").trim();
		if (name.isEmpty()) {
			name = "documento";
		}
		if (name.length() > 255) {
			name = name.substring(name.length() - 255);
		}
		return name;
	}

	private static MessageDigest newSha256() {
		try {
			return MessageDigest.getInstance("SHA-256");
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	private static ResponseStatusException bad(String message) {
		return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
	}
}