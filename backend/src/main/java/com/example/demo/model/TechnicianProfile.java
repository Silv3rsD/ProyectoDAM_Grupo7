package com.example.demo.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Solicitud de alta de técnico. La cuenta (users) queda PENDING hasta que un ADMIN la revisa.
 * review_note es el motivo escrito por el ADMIN (obligatorio al rechazar).
 */
@Entity
@Table(name = "technician_profiles")
public class TechnicianProfile {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "workshop_name", length = 150)
    private String workshopName;

    @Column(name = "accreditation_number", nullable = false, length = 100)
    private String accreditationNumber;

    @Column(name = "review_note")
    private String reviewNote;

    @Column(name = "reviewed_by")
    private Long reviewedBy;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    protected TechnicianProfile() {}

    public TechnicianProfile(Long userId, String workshopName, String accreditationNumber) {
        this.userId = userId;
        this.workshopName = workshopName;
        this.accreditationNumber = accreditationNumber;
    }

    /** Registra quién resolvió la solicitud, cuándo y el motivo. */
    public void review(Long adminId, String note) {
        this.reviewedBy = adminId;
        this.reviewNote = note;
        this.reviewedAt = LocalDateTime.now();
    }

    public Long getUserId() { return userId; }
    public String getWorkshopName() { return workshopName; }
    public String getAccreditationNumber() { return accreditationNumber; }
    public String getReviewNote() { return reviewNote; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
}