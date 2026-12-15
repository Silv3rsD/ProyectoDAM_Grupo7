package com.example.demo.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Vehículo visto por un ADMIN: incluye quién lo propuso, el estado de revisión,
 * el motivo y los metadatos de sus documentos (nunca rutas ni hashes).
 */
public record AdminVehicleResponse(
        String vin,
        String licensePlate,
        String brand,
        String model,
        Integer manufacturingYear,
        Integer currentMileage,
        String reviewStatus,
        String reviewNote,
        String createdBy,
        LocalDateTime createdAt,
        LocalDateTime reviewedAt,
        List<DocumentResponse> documents) {
}