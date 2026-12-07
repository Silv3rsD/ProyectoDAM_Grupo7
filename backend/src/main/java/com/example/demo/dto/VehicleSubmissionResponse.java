package com.example.demo.dto;

import com.example.demo.model.Vehicle;

/**
 * Respuesta al proponer un vehículo: datos básicos y estado de revisión.
 */
public record VehicleSubmissionResponse(
        String vin,
        String licensePlate,
        String brand,
        String model,
        Integer manufacturingYear,
        Integer currentMileage,
        String reviewStatus) {

    public static VehicleSubmissionResponse from(Vehicle v) {
        return new VehicleSubmissionResponse(v.getVin(), v.getLicensePlate(), v.getBrand(), v.getModel(),
                v.getManufacturingYear(), v.getCurrentMileage(), v.getReviewStatus().name());
    }
}