package com.example.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import com.example.demo.model.AccountStatus;
import com.example.demo.model.Role;

/** Iteración 6 (parte 2): revisión y gestión del historial por el administrador. */
public class AdminRecordReviewTests extends RecordTestBase {

    private Long adminId;
    private String userToken;
    private String adminToken;

    @BeforeEach
    public void prepararUsuarios() throws Exception {
        createUser("junit_user", Role.INDIVIDUAL, AccountStatus.ACTIVE, PASS);
        adminId = createUser("junit_admin", Role.ADMIN, AccountStatus.ACTIVE, PASS).getId();
        userToken = loginToken("junit_user", PASS);
        adminToken = loginToken("junit_admin", PASS);
        insertVehicle(1, "APPROVED");
    }

    private Integer createItv() throws Exception {
        postRecord(userToken, vin(1), "itv", itvJson()).andExpect(status().isCreated());
        return lastId("itv", "inspection_id", vin(1));
    }

    private ResultActions decide(String token, String type, Integer id, String json) throws Exception {
        return mvc.perform(patch("/api/admin/records/" + type + "/" + id + "/decision")
                .header("Authorization", bearer(token)).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions putJson(String token, String path, String json) throws Exception {
        return mvc.perform(put("/api/admin/records/" + path).header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String itvStatus(Integer id) {
        return jdbc.queryForObject("SELECT review_status FROM itv WHERE inspection_id = ?", String.class, id);
    }

    @Test
    public void lista_pendientes_conFiltroPorTipo() throws Exception {
        createItv();
        postRecord(userToken, vin(1), "fines", fineJson()).andExpect(status().isCreated());

        String all = mvc.perform(get("/api/admin/records").param("status", "PENDING")
                .header("Authorization", bearer(adminToken))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(all.contains("\"type\":\"ITV\"") && all.contains("\"type\":\"FINE\""));

        String onlyFines = mvc.perform(get("/api/admin/records").param("type", "fine")
                .header("Authorization", bearer(adminToken))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(onlyFines.contains("\"type\":\"FINE\""));
        assertFalse(onlyFines.contains("\"type\":\"ITV\""));
    }

    @Test
    public void lista_noAdminRecibe403_anonimoRecibe401() throws Exception {
        mvc.perform(get("/api/admin/records").header("Authorization", bearer(userToken)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/records")).andExpect(status().isUnauthorized());
    }

    @Test
    public void detalle_incluyeAutorYDocumentos() throws Exception {
        Integer id = createItv();
        uploadRecordDocument(userToken, "itvId", id, filePdf("acta.pdf")).andExpect(status().isCreated());

        String body = mvc.perform(get("/api/admin/records/itv/" + id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("junit_user"));
        assertTrue(body.contains("acta.pdf"));
        assertFalse(body.contains("storageKey"));
    }

    @Test
    public void detalle_inexistenteDa404_tipoInvalidoDa400() throws Exception {
        mvc.perform(get("/api/admin/records/itv/999999999").header("Authorization", bearer(adminToken)))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/records/xyz/1").header("Authorization", bearer(adminToken)))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void aprobar_registraAdminYFecha() throws Exception {
        Integer id = createItv();

        decide(adminToken, "itv", id, "{\"decision\":\"APPROVED\"}").andExpect(status().isOk());

        assertEquals("APPROVED", itvStatus(id));
        assertEquals(adminId,
                jdbc.queryForObject("SELECT reviewed_by FROM itv WHERE inspection_id = ?", Long.class, id));
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM itv WHERE inspection_id = ? AND reviewed_at IS NOT NULL", Integer.class, id));
    }

    @Test
    public void rechazar_sinMotivo_devuelve400() throws Exception {
        Integer id = createItv();

        decide(adminToken, "itv", id, "{\"decision\":\"REJECTED\"}").andExpect(status().isBadRequest());

        assertEquals("PENDING", itvStatus(id));
    }

    @Test
    public void rechazar_conMotivo_guardaMotivo() throws Exception {
        Integer id = createItv();

        decide(adminToken, "itv", id, "{\"decision\":\"REJECTED\",\"note\":\"Documento ilegible\"}")
                .andExpect(status().isOk());

        assertEquals("REJECTED", itvStatus(id));
        assertEquals("Documento ilegible",
                jdbc.queryForObject("SELECT review_note FROM itv WHERE inspection_id = ?", String.class, id));
    }

    @Test
    public void decidirDosVeces_devuelve409() throws Exception {
        Integer id = createItv();
        decide(adminToken, "itv", id, "{\"decision\":\"APPROVED\"}").andExpect(status().isOk());

        decide(adminToken, "itv", id, "{\"decision\":\"REJECTED\",\"note\":\"x\"}")
                .andExpect(status().isConflict());

        assertEquals("APPROVED", itvStatus(id));
    }

    @Test
    public void noAdmin_noPuedeDecidir_403() throws Exception {
        Integer id = createItv();

        decide(userToken, "itv", id, "{\"decision\":\"APPROVED\"}").andExpect(status().isForbidden());

        assertEquals("PENDING", itvStatus(id));
    }

    @Test
    public void admin_editaItv_sinCambiarElEstado() throws Exception {
        Integer id = createItv();

        putJson(adminToken, "itv/" + id, itvJson().replace("FAVORABLE", "DESFAVORABLE")).andExpect(status().isOk());

        assertEquals("DESFAVORABLE",
                jdbc.queryForObject("SELECT result FROM itv WHERE inspection_id = ?", String.class, id));
        assertEquals("PENDING", itvStatus(id));
    }

    @Test
    public void admin_editaMultaReparacionYOtro() throws Exception {
        postRecord(userToken, vin(1), "fines", fineJson()).andExpect(status().isCreated());
        postRecord(userToken, vin(1), "repairs", repairJson()).andExpect(status().isCreated());
        postRecord(userToken, vin(1), "records", otherJson()).andExpect(status().isCreated());
        Integer fineId = lastId("fines", "fine_id", vin(1));
        Integer repairId = lastId("repairs", "repair_id", vin(1));
        Integer otherId = lastId("others", "other_record_id", vin(1));

        putJson(adminToken, "fine/" + fineId, fineJson().replace("120.50", "99.99")).andExpect(status().isOk());
        putJson(adminToken, "repair/" + repairId, repairJson().replace("Cambio de frenos", "Cambio de aceite"))
                .andExpect(status().isOk());
        putJson(adminToken, "other/" + otherId, "{\"description\":\"Nueva descripcion\"}")
                .andExpect(status().isOk());

        BigDecimal amount = jdbc.queryForObject("SELECT amount FROM fines WHERE fine_id = ?", BigDecimal.class,
                fineId);
        assertEquals(0, new BigDecimal("99.99").compareTo(amount));
        assertEquals("Cambio de aceite",
                jdbc.queryForObject("SELECT repair_type FROM repairs WHERE repair_id = ?", String.class, repairId));
        assertEquals("Nueva descripcion", jdbc.queryForObject(
                "SELECT description FROM others WHERE other_record_id = ?", String.class, otherId));
    }

    @Test
    public void edicionInvalida_devuelve400() throws Exception {
        Integer id = createItv();

        putJson(adminToken, "itv/" + id, itvJson().replace("FAVORABLE", "")).andExpect(status().isBadRequest());

        assertEquals("FAVORABLE",
                jdbc.queryForObject("SELECT result FROM itv WHERE inspection_id = ?", String.class, id));
    }

    @Test
    public void noAdmin_noPuedeEditar_403() throws Exception {
        Integer id = createItv();

        putJson(userToken, "itv/" + id, itvJson()).andExpect(status().isForbidden());
    }

    @Test
    public void borrar_sinDocumentos_devuelve204() throws Exception {
        Integer id = createItv();

        mvc.perform(delete("/api/admin/records/itv/" + id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());

        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM itv WHERE inspection_id = ?", Integer.class, id));
    }

    @Test
    public void borrar_conDocumentos_devuelve409_yConserva() throws Exception {
        Integer id = createItv();
        uploadRecordDocument(userToken, "itvId", id, filePdf("acta.pdf")).andExpect(status().isCreated());

        mvc.perform(delete("/api/admin/records/itv/" + id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isConflict());

        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM itv WHERE inspection_id = ?", Integer.class, id));
    }

    @Test
    public void noAdmin_noPuedeBorrar_403() throws Exception {
        Integer id = createItv();

        mvc.perform(delete("/api/admin/records/itv/" + id).header("Authorization", bearer(userToken)))
                .andExpect(status().isForbidden());

        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM itv WHERE inspection_id = ?", Integer.class, id));
    }
}