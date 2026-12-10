package com.example.demo.model;

import java.time.LocalDateTime;

import org.springframework.data.domain.Persistable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

/**
 * ENTIDAD: representa una fila de la tabla "vehicles" de MySQL.
 * Cada atributo se corresponde con una columna (@Column indica el nombre real en la BD).
 * Los datos de autoría y revisión están aquí, pero las respuestas públicas se construyen
 * con DTOs que no los incluyen.
 */
@Entity
@Table(name = "vehicles")
public class Vehicle implements Persistable<String> {

    @Id
    @Column(name = "vin_number", length = 17)
    private String vin;

    @Column(name = "license_plate", nullable = false, unique = true, length = 15)
    private String licensePlate;

    private String brand;

    private String model;

    @Column(name = "manufacturing_year")
    private Integer manufacturingYear;

    @Column(name = "current_mileage")
    private Integer currentMileage;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "created_by")
    private Long createdBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "review_status", nullable = false)
    private ReviewStatus reviewStatus = ReviewStatus.PENDING;

    @Column(name = "review_note")
    private String reviewNote;

    @Column(name = "reviewed_by")
    private Long reviewedBy;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Transient
    private boolean newEntity = true;

    protected Vehicle() {}

    public Vehicle(String vin, String licensePlate, String brand, String model, Integer manufacturingYear,
            Integer currentMileage, Long createdBy) {
        this.vin = vin;
        this.licensePlate = licensePlate;
        this.brand = brand;
        this.model = model;
        this.manufacturingYear = manufacturingYear;
        this.currentMileage = currentMileage;
        this.createdBy = createdBy;
    }

    /** Registra la decisión del ADMIN: estado, quién, cuándo y el motivo. */
    public void review(ReviewStatus status, Long adminId, String note) {
        this.reviewStatus = status;
        this.reviewedBy = adminId;
        this.reviewNote = note;
        this.reviewedAt = LocalDateTime.now();
    }

    /** Edición de datos por el ADMIN (no cambia el VIN ni el estado de revisión). */
    public void update(String licensePlate, String brand, String model, Integer manufacturingYear,
            Integer currentMileage) {
        this.licensePlate = licensePlate;
        this.brand = brand;
        this.model = model;
        this.manufacturingYear = manufacturingYear;
        this.currentMileage = currentMileage;
    }

    @Override
    public String getId() { return vin; }

    @Override
    public boolean isNew() { return newEntity; }

    @PostLoad
    @PostPersist
    void markNotNew() { this.newEntity = false; }

    public String getVin() { return vin; }
    public String getLicensePlate() { return licensePlate; }
    public String getBrand() { return brand; }
    public String getModel() { return model; }
    public Integer getManufacturingYear() { return manufacturingYear; }
    public Integer getCurrentMileage() { return currentMileage; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public Long getCreatedBy() { return createdBy; }
    public ReviewStatus getReviewStatus() { return reviewStatus; }
    public String getReviewNote() { return reviewNote; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
}