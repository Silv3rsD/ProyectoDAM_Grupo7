package com.example.demo.model;

import java.time.LocalDateTime;
import java.util.Map;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.MappedSuperclass;

/**
 * Campos comunes de los registros del historial: vehículo, autor y revisión del ADMIN.
 */
@MappedSuperclass
public abstract class HistoryRecord {

	@Column(name = "vin_number", nullable = false, length = 17, updatable = false)
	private String vehicleVin;

	@Column(name = "submitted_by", nullable = false, updatable = false)
	private Long submittedBy;

	@Enumerated(EnumType.STRING)
	@Column(name = "review_status", nullable = false)
	private ReviewStatus reviewStatus = ReviewStatus.PENDING;

	@Column(name = "review_note")
	private String reviewNote;

	@Column(name = "reviewed_by")
	private Long reviewedBy;

	@Column(name = "reviewed_at")
	private LocalDateTime reviewedAt;

	protected HistoryRecord() {}

	protected HistoryRecord(String vehicleVin, Long submittedBy) {
		this.vehicleVin = vehicleVin;
		this.submittedBy = submittedBy;
	}

	//Registro de la decisión del admin
	public void review(ReviewStatus status, Long adminId, String note) {
		this.reviewStatus = status;
		this.reviewedBy = adminId;
		this.reviewNote = note;
		this.reviewedAt = LocalDateTime.now();
	}

	public abstract Integer getRecordId();

	public abstract RecordType getType();

	//Datos propios del tipo de registro
	public abstract Map<String, Object> data();

	public String getVehicleVin() { return vehicleVin; }
	public Long getSubmittedBy() { return submittedBy; }
	public ReviewStatus getReviewStatus() { return reviewStatus; }
	public String getReviewNote() { return reviewNote; }
	public Long getReviewedBy() { return reviewedBy; }
	public LocalDateTime getReviewedAt() { return reviewedAt; }
}