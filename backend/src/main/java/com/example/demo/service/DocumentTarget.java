package com.example.demo.service;

/**
 * Destino de un documento: un vehículo, un registro (ITV, multa, reparación u otro)
 * o un perfil de técnico. Debe haber exactamente uno.
 */
public record DocumentTarget(
        String vehicleVin,
        Integer itvId,
        Integer fineId,
        Integer repairId,
        Integer otherRecordId,
        Long technicianUserId) {

    public DocumentTarget {
        int count = 0;
        if (vehicleVin != null) count++;
        if (itvId != null) count++;
        if (fineId != null) count++;
        if (repairId != null) count++;
        if (otherRecordId != null) count++;
        if (technicianUserId != null) count++;
        if (count != 1) {
            throw new IllegalArgumentException("Un documento debe tener exactamente un destino");
        }
    }

    public static DocumentTarget vehicle(String vin) {
        return new DocumentTarget(vin, null, null, null, null, null);
    }

    public static DocumentTarget itv(Integer id) {
        return new DocumentTarget(null, id, null, null, null, null);
    }

    public static DocumentTarget fine(Integer id) {
        return new DocumentTarget(null, null, id, null, null, null);
    }

    public static DocumentTarget repair(Integer id) {
        return new DocumentTarget(null, null, null, id, null, null);
    }

    public static DocumentTarget otherRecord(Integer id) {
        return new DocumentTarget(null, null, null, null, id, null);
    }

    public static DocumentTarget technician(Long userId) {
        return new DocumentTarget(null, null, null, null, null, userId);
    }
}