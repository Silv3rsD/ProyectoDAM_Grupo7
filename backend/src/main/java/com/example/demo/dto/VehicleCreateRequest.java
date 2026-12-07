package com.example.demo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Propuesta de un vehículo nuevo. No incluye autor ni estado: los fija el backend.
 * VIN: 17 caracteres, sin I, O ni Q.
 */
public record VehicleCreateRequest(
        @NotBlank @Pattern(regexp = "^[A-HJ-NPR-Za-hj-npr-z0-9]{17}$", message = "VIN inválido") String vin,
        @NotBlank @Pattern(regexp = "^[A-Za-z0-9-]{4,15}$", message = "Matrícula inválida") String licensePlate,
        @NotBlank @Size(max = 50) String brand,
        @NotBlank @Size(max = 50) String model,
        @NotNull @Min(1901) @Max(2100) Integer manufacturingYear,
        @NotNull @Min(0) Integer currentMileage) {
}