package com.example.demo.service;

import java.time.LocalDate;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class RecordRules {

	private RecordRules() {
	}

	/** La próxima inspección no puede ser anterior a la realizada. */
	public static void checkItvDates(LocalDate inspectionDate, LocalDate nextInspectionDate) {
		if (nextInspectionDate != null && nextInspectionDate.isBefore(inspectionDate)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"La próxima inspección no puede ser anterior a la realizada");
		}
	}

	public static ResponseStatusException notFound() {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro no encontrado");
	}
}