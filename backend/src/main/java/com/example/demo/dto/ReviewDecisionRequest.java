package com.example.demo.dto;

import com.example.demo.model.ReviewStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Decisión del ADMIN: APPROVED o REJECTED. note es el motivo (obligatorio al rechazar).
 */
public record ReviewDecisionRequest(
        @NotNull ReviewStatus decision,
        @Size(max = 2000) String note) {
}