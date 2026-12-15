package com.example.demo;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Iteración 2: la búsqueda pública solo devuelve vehículos APPROVED. */
public class PublicVehicleSearchTests extends ApiTestBase {

    @BeforeEach
    public void insertarVehiculos() {
        insertVehicle("TESTVIN0000000001", "TST0001", "APPROVED");
        insertVehicle("TESTVIN0000000002", "TST0002", "PENDING");
        insertVehicle("TESTVIN0000000003", "TST0003", "REJECTED");
    }

    private void insertVehicle(String vin, String plate, String reviewStatus) {
        jdbc.update("INSERT INTO vehicles (vin_number, license_plate, brand, model, manufacturing_year, "
                + "current_mileage, review_status) VALUES (?, ?, 'MarcaTest', 'ModeloTest', 2020, 1000, ?)",
                vin, plate, reviewStatus);
    }

    @Test
    public void vehiculoAprobado_seDevuelveConSusDatos() throws Exception {
        String body = mvc.perform(get("/api/public/vehicles/plate/TST0001"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("TST0001"));
        assertTrue(body.contains("MarcaTest"));
    }

    @Test
    public void respuestaPublica_noExponeDatosInternos() throws Exception {
        String body = mvc.perform(get("/api/public/vehicles/plate/TST0001"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertFalse(body.contains("createdBy"));
        assertFalse(body.contains("reviewStatus"));
        assertFalse(body.contains("reviewNote"));
    }

    @Test
    public void matriculaEnMinusculas_seNormaliza() throws Exception {
        mvc.perform(get("/api/public/vehicles/plate/tst0001")).andExpect(status().isOk());
    }
    
    @Test
    public void matriculaConEspacios_seNormaliza() throws Exception {
        mvc.perform(get("/api/public/vehicles/plate/{plate}", "TST 0001")).andExpect(status().isOk());
    }

    @Test
    public void vehiculoPendiente_noEsVisible() throws Exception {
        mvc.perform(get("/api/public/vehicles/plate/TST0002")).andExpect(status().isNotFound());
    }

    @Test
    public void vehiculoRechazado_noEsVisible() throws Exception {
        mvc.perform(get("/api/public/vehicles/plate/TST0003")).andExpect(status().isNotFound());
    }

    @Test
    public void matriculaInexistente_devuelve404() throws Exception {
        mvc.perform(get("/api/public/vehicles/plate/ZZZ9999")).andExpect(status().isNotFound());
    }

    @Test
    public void matriculaInvalida_devuelve400() throws Exception {
        mvc.perform(get("/api/public/vehicles/plate/ab")).andExpect(status().isBadRequest());
    }
}