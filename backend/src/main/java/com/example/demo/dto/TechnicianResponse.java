package com.example.demo.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Solicitud de técnico vista por un ADMIN. En el listado, documents va vacío;
 * en el detalle trae los metadatos de los documentos (nunca rutas ni hashes).
 */
public record TechnicianResponse(
        Long userId,
        String username,
        String email,
        String workshopName,
        String accreditationNumber,
        String accountStatus,
        String reviewNote,
        LocalDateTime reviewedAt,
        List<DocumentResponse> documents) {
}