package com.example.demo.service;

import java.time.Year;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * Normalización y validaciones comunes de los datos de un vehículo.
 */
public final class VehicleRules {

	private VehicleRules() {
	}

	public static String normalizeVin(String vin) {
		return vin == null ? "" : vin.trim().toUpperCase(Locale.ROOT);
	}

	public static String normalizePlate(String plate) {
		return plate == null ? "" : plate.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
	}

	/** El año no puede ser posterior al año que viene. */
	public static void checkYear(Integer year) {
		if (year == null || year > Year.now().getValue() + 1) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Año de fabricación inválido");
		}
	}
}
