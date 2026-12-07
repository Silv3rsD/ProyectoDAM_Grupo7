package com.example.demo.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.ReviewDecisionRequest;
import com.example.demo.model.ReviewStatus;

/**
 * Reglas comunes de las decisiones del ADMIN (vehículos y, después, registros del historial):
 * solo APPROVED o REJECTED, y el motivo es obligatorio al rechazar.
 */
public final class ReviewRules {

	private ReviewRules() {
	}

	/** Valida la decisión y devuelve el motivo limpio (o null si no hay). */
	public static String checkedNote(ReviewDecisionRequest req) {
		ReviewStatus decision = req.decision();
		String note = (req.note() == null || req.note().isBlank()) ? null : req.note().trim();

		if (decision == ReviewStatus.PENDING) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La decisión debe ser APPROVED o REJECTED");
		}
		if (decision == ReviewStatus.REJECTED && note == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indica el motivo del rechazo");
		}
		return note;
	}
}