package com.example.demo.model;

import java.time.LocalDateTime;

import com.example.demo.service.DocumentTarget;
import com.example.demo.service.FileStorageService.StoredFile;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Metadatos de un archivo guardado en disco.
 * Cada documento pertenece a exactamente un destino (lo garantiza el CHECK de la tabla).
 */
@Entity
@Table(name = "documents")
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "uploader_user_id", nullable = false)
    private Long uploaderUserId;

    @Column(name = "storage_key", nullable = false, unique = true, length = 100)
    private String storageKey;

    @Column(name = "original_filename", nullable = false)
    private String originalFilename;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "file_size", nullable = false)
    private Long fileSize;

    @Column(nullable = false, length = 64)
    private String sha256;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "vehicle_vin", length = 17)
    private String vehicleVin;

    @Column(name = "itv_id")
    private Integer itvId;

    @Column(name = "fine_id")
    private Integer fineId;

    @Column(name = "repair_id")
    private Integer repairId;

    @Column(name = "other_record_id")
    private Integer otherRecordId;

    @Column(name = "technician_user_id")
    private Long technicianUserId;

    protected Document() {}

    public Document(Long uploaderUserId, StoredFile file, DocumentTarget target) {
        this.uploaderUserId = uploaderUserId;
        this.storageKey = file.storageKey();
        this.originalFilename = file.originalFilename();
        this.contentType = file.contentType();
        this.fileSize = file.size();
        this.sha256 = file.sha256();
        this.vehicleVin = target.vehicleVin();
        this.itvId = target.itvId();
        this.fineId = target.fineId();
        this.repairId = target.repairId();
        this.otherRecordId = target.otherRecordId();
        this.technicianUserId = target.technicianUserId();
    }

    public Long getId() { return id; }
    public Long getUploaderUserId() { return uploaderUserId; }
    public String getStorageKey() { return storageKey; }
    public String getOriginalFilename() { return originalFilename; }
    public String getContentType() { return contentType; }
    public Long getFileSize() { return fileSize; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}