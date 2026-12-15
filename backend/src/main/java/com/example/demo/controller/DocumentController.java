package com.example.demo.controller;

import java.nio.charset.StandardCharsets;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.DocumentResponse;
import com.example.demo.model.Document;
import com.example.demo.service.DocumentService;
import com.example.demo.service.DocumentTarget;
import com.example.demo.service.FileStorageService;

/**
 * Documentos adjuntos. Nunca son públicos: solo ADMIN o quien los subió.
 */
@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService service;
    private final FileStorageService storage;

    public DocumentController(DocumentService service, FileStorageService storage) {
        this.service = service;
        this.storage = storage;
    }

    /**
     * Sube un archivo (parte "file") y lo asocia a exactamente un destino:
     * vehicleVin, itvId, fineId, repairId u otherRecordId.
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse upload(@RequestPart("file") MultipartFile file,
            @RequestParam(required = false) String vehicleVin, @RequestParam(required = false) Integer itvId,
            @RequestParam(required = false) Integer fineId, @RequestParam(required = false) Integer repairId,
            @RequestParam(required = false) Integer otherRecordId, Authentication authentication) {
        int targets = 0;
        for (Object o : new Object[] { vehicleVin, itvId, fineId, repairId, otherRecordId }) {
            if (o != null) {
                targets++;
            }
        }
        if (targets != 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Indica exactamente un destino: vehicleVin, itvId, fineId, repairId u otherRecordId");
        }
        if (vehicleVin != null) {
            return DocumentResponse.from(service.uploadForVehicle(file, authentication.getName(), vehicleVin));
        }
        DocumentTarget target = itvId != null ? DocumentTarget.itv(itvId)
                : fineId != null ? DocumentTarget.fine(fineId)
                : repairId != null ? DocumentTarget.repair(repairId) : DocumentTarget.otherRecord(otherRecordId);
        return DocumentResponse.from(service.uploadForRecord(file, authentication.getName(), target));
    }

    @GetMapping("/{id}")
    public DocumentResponse metadata(@PathVariable Long id, Authentication authentication) {
        return DocumentResponse.from(service.getAuthorized(id, authentication.getName()));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id, Authentication authentication) {
        Document doc = service.getAuthorized(id, authentication.getName());
        Resource resource = new FileSystemResource(storage.load(doc.getStorageKey()));

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(doc.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(doc.getOriginalFilename(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(resource);
    }
}