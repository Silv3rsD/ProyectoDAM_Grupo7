package com.example.demo.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.example.demo.model.HistoryRecord;

/**
 * Registro del historial visto por quien lo aporta o por un ADMIN.
 * Los datos propios del tipo van en "data".
 */
public record RecordResponse(
		String type,
		Integer id,
		String vin,
		String reviewStatus,
		String reviewNote,
		String submittedBy,
		LocalDateTime reviewedAt,
		Map<String, Object> data,
		List<DocumentResponse> documents) {

	public static RecordResponse from(HistoryRecord r, String submittedBy, List<DocumentResponse> documents) {
		return new RecordResponse(r.getType().name(), r.getRecordId(), r.getVehicleVin(),
				r.getReviewStatus().name(), r.getReviewNote(), submittedBy, r.getReviewedAt(), r.data(),
				documents);
	}
}