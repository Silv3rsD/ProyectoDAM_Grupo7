package com.example.demo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

/** Utilidades comunes de las pruebas del historial. */
public abstract class RecordTestBase extends VehicleTestBase {

    /** Inserta un vehículo de prueba directamente en la BD con el estado indicado. */
    protected void insertVehicle(int n, String reviewStatus) {
        jdbc.update("INSERT INTO vehicles (vin_number, license_plate, brand, model, manufacturing_year, "
                + "current_mileage, review_status) VALUES (?, ?, 'Marca', 'Modelo', 2020, 1000, ?)",
                vin(n), plate(n), reviewStatus);
    }

    protected static String itvJson() {
        return "{\"inspectionDate\":\"2024-05-10\",\"completed\":true,\"nextInspectionDate\":\"2026-05-10\","
                + "\"result\":\"FAVORABLE\",\"recordedMileage\":45000}";
    }

    protected static String fineJson() {
        return "{\"fineNumber\":\"F-0001\",\"description\":\"Exceso de velocidad\",\"completed\":false,"
                + "\"fineDate\":\"2024-03-01\",\"amount\":120.50}";
    }

    protected static String repairJson() {
        return "{\"repairType\":\"Cambio de frenos\",\"completed\":true,\"reason\":\"Desgaste\","
                + "\"repairDate\":\"2024-02-15\",\"workshop\":\"Taller Test\"}";
    }

    protected static String otherJson() {
        return "{\"description\":\"Cambio de propietario\"}";
    }

    /** path: itv, fines, repairs o records. */
    protected ResultActions postRecord(String token, String vin, String path, String json) throws Exception {
        return mvc.perform(post("/api/vehicles/" + vin + "/" + path).header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected Integer lastId(String table, String idColumn, String vin) {
        return jdbc.queryForObject("SELECT MAX(" + idColumn + ") FROM " + table + " WHERE vin_number = ?",
                Integer.class, vin);
    }

    /** param: itvId, fineId, repairId u otherRecordId. */
    protected ResultActions uploadRecordDocument(String token, String param, Integer id, MockMultipartFile file)
            throws Exception {
        return mvc.perform(multipart("/api/documents").file(file).param(param, String.valueOf(id))
                .header("Authorization", bearer(token)));
    }
}