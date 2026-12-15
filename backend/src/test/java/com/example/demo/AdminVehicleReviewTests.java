package com.example.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import com.example.demo.model.AccountStatus;
import com.example.demo.model.Role;

/** Iteración 5 (parte 2): cola de revisión, decisión, edición y borrado de vehículos por el ADMIN. */
public class AdminVehicleReviewTests extends VehicleTestBase {

    private Long adminId;
    private String adminToken;
    private String userToken;

    @BeforeEach
    public void prepararDatos() throws Exception {
        adminId = createUser("junit_admin", Role.ADMIN, AccountStatus.ACTIVE, PASS).getId();
        createUser("junit_user", Role.INDIVIDUAL, AccountStatus.ACTIVE, PASS);
        adminToken = loginToken("junit_admin", PASS);
        userToken = loginToken("junit_user", PASS);

        proposeVehicle(userToken, vin(1), plate(1)).andExpect(status().isCreated());
    }

    private ResultActions decide(String token, String vin, String json) throws Exception {
        return mvc.perform(patch("/api/admin/vehicles/" + vin + "/decision")
                .header("Authorization", bearer(token)).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions edit(String token, String vin, String plate) throws Exception {
        String json = "{\"licensePlate\":\"" + plate + "\",\"brand\":\"Otra\",\"model\":\"Nuevo\","
                + "\"manufacturingYear\":2022,\"currentMileage\":50000}";
        return mvc.perform(put("/api/admin/vehicles/" + vin).header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    public void admin_listaLosVehiculosPendientes() throws Exception {
        String body = mvc.perform(get("/api/admin/vehicles").param("status", "PENDING")
                .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertTrue(body.contains(vin(1)));
    }

    @Test
    public void usuarioNoAdmin_noPuedeVerLaCola_yAnonimoRecibe401() throws Exception {
        mvc.perform(get("/api/admin/vehicles").header("Authorization", bearer(userToken)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/vehicles")).andExpect(status().isUnauthorized());
    }

    @Test
    public void admin_veElDetalleConQuienLoPropuso() throws Exception {
        String body = mvc.perform(get("/api/admin/vehicles/" + vin(1)).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("junit_user"));
        assertTrue(body.contains("PENDING"));
    }

    @Test
    public void detalleDeVehiculoInexistente_devuelve404() throws Exception {
        mvc.perform(get("/api/admin/vehicles/" + vin(9)).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNotFound());
    }

    @Test
    public void aprobar_publicaElVehiculo_yRegistraLaAuditoria() throws Exception {
        decide(adminToken, vin(1), "{\"decision\":\"APPROVED\"}").andExpect(status().isOk());

        mvc.perform(get("/api/public/vehicles/plate/" + plate(1))).andExpect(status().isOk());
        assertEquals("APPROVED",
                jdbc.queryForObject("SELECT review_status FROM vehicles WHERE vin_number = ?", String.class, vin(1)));
        assertEquals(adminId,
                jdbc.queryForObject("SELECT reviewed_by FROM vehicles WHERE vin_number = ?", Long.class, vin(1)));
        assertTrue(jdbc.queryForObject("SELECT reviewed_at IS NOT NULL FROM vehicles WHERE vin_number = ?",
                Boolean.class, vin(1)));
    }

    @Test
    public void rechazarSinMotivo_devuelve400() throws Exception {
        decide(adminToken, vin(1), "{\"decision\":\"REJECTED\"}").andExpect(status().isBadRequest());

        assertEquals("PENDING",
                jdbc.queryForObject("SELECT review_status FROM vehicles WHERE vin_number = ?", String.class, vin(1)));
    }

    @Test
    public void rechazarConMotivo_noSePublica_yGuardaElMotivo() throws Exception {
        decide(adminToken, vin(1), "{\"decision\":\"REJECTED\",\"note\":\"VIN no coincide con la ficha\"}")
                .andExpect(status().isOk());

        mvc.perform(get("/api/public/vehicles/plate/" + plate(1))).andExpect(status().isNotFound());
        assertEquals("VIN no coincide con la ficha",
                jdbc.queryForObject("SELECT review_note FROM vehicles WHERE vin_number = ?", String.class, vin(1)));
    }

    @Test
    public void decidirDosVeces_devuelve409() throws Exception {
        decide(adminToken, vin(1), "{\"decision\":\"APPROVED\"}").andExpect(status().isOk());

        decide(adminToken, vin(1), "{\"decision\":\"REJECTED\",\"note\":\"Otra vez\"}")
                .andExpect(status().isConflict());
    }

    @Test
    public void usuarioNoAdmin_noPuedeDecidir() throws Exception {
        decide(userToken, vin(1), "{\"decision\":\"APPROVED\"}").andExpect(status().isForbidden());

        assertEquals("PENDING",
                jdbc.queryForObject("SELECT review_status FROM vehicles WHERE vin_number = ?", String.class, vin(1)));
    }

    @Test
    public void admin_editaLosDatosDelVehiculo() throws Exception {
        edit(adminToken, vin(1), plate(99)).andExpect(status().isOk());

        assertEquals("Otra", jdbc.queryForObject("SELECT brand FROM vehicles WHERE vin_number = ?", String.class,
                vin(1)));
        assertEquals(plate(99), jdbc.queryForObject("SELECT license_plate FROM vehicles WHERE vin_number = ?",
                String.class, vin(1)));
        assertEquals("PENDING",
                jdbc.queryForObject("SELECT review_status FROM vehicles WHERE vin_number = ?", String.class, vin(1)));
    }

    @Test
    public void editarConMatriculaDeOtroVehiculo_devuelve409() throws Exception {
        proposeVehicle(userToken, vin(2), plate(2)).andExpect(status().isCreated());

        edit(adminToken, vin(1), plate(2)).andExpect(status().isConflict());
    }

    @Test
    public void usuarioNoAdmin_noPuedeEditar() throws Exception {
        edit(userToken, vin(1), plate(99)).andExpect(status().isForbidden());
    }

    @Test
    public void admin_borraUnVehiculoSinDocumentos() throws Exception {
        mvc.perform(delete("/api/admin/vehicles/" + vin(1)).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());

        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM vehicles WHERE vin_number = ?", Integer.class,
                vin(1)));
    }

    @Test
    public void borrarUnVehiculoConDocumentos_devuelve409_yNoLoBorra() throws Exception {
        uploadVehicleDocument(userToken, vin(1), filePdf("ficha.pdf")).andExpect(status().isCreated());

        mvc.perform(delete("/api/admin/vehicles/" + vin(1)).header("Authorization", bearer(adminToken)))
                .andExpect(status().isConflict());

        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM vehicles WHERE vin_number = ?", Integer.class,
                vin(1)));
    }

    @Test
    public void usuarioNoAdmin_noPuedeBorrar() throws Exception {
        mvc.perform(delete("/api/admin/vehicles/" + vin(1)).header("Authorization", bearer(userToken)))
                .andExpect(status().isForbidden());
    }
}