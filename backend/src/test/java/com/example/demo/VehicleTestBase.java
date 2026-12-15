package com.example.demo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.nio.charset.StandardCharsets;

import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

/** Utilidades comunes de las pruebas de vehículos. */
public abstract class VehicleTestBase extends ApiTestBase {

    /** VIN válido de prueba (17 caracteres, sin I, O ni Q). */
    protected static String vin(int n) {
        return String.format("ZZT%014d", n);
    }

    protected static String plate(int n) {
        return String.format("ZZT%04d", n);
    }

    protected String vehicleJson(String vin, String plate) {
        return "{\"vin\":\"" + vin + "\",\"licensePlate\":\"" + plate + "\",\"brand\":\"Marca\","
                + "\"model\":\"Modelo\",\"manufacturingYear\":2021,\"currentMileage\":45000}";
    }

    protected ResultActions proposeVehicle(String token, String vin, String plate) throws Exception {
        return mvc.perform(post("/api/vehicles").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(vehicleJson(vin, plate)));
    }

    protected ResultActions uploadVehicleDocument(String token, String vin, MockMultipartFile file)
            throws Exception {
        return mvc.perform(multipart("/api/documents").file(file).param("vehicleVin", vin)
                .header("Authorization", bearer(token)));
    }

    protected static MockMultipartFile filePdf(String filename) {
        return new MockMultipartFile("file", filename, "application/pdf",
                "%PDF-1.4 prueba".getBytes(StandardCharsets.US_ASCII));
    }
}