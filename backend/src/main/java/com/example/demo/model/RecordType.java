package com.example.demo.model;

import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public enum RecordType {
	ITV, FINE, REPAIR, OTHER;

	/** Acepta mayúsculas o minúsculas; si no existe, 400. */
	public static RecordType parse(String raw) {
		try {
			return valueOf(raw.trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException | NullPointerException e) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo de registro inválido");
		}
	}
}
