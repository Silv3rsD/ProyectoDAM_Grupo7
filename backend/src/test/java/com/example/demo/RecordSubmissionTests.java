package com.example.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.example.demo.model.AccountStatus;
import com.example.demo.model.Role;

/** Iteración 6 (parte 1): aportaciones al historial (ITV, multas, reparaciones y otros). */
public class RecordSubmissionTests extends RecordTestBase {

    private Long userId;
    private Long adminId;
    private String userToken;
    private String adminToken;

    @BeforeEach
    public void prepararUsuarios() throws Exception {
        userId = createUser("junit_user", Role.INDIVIDUAL, AccountStatus.ACTIVE, PASS).getId();
        adminId = createUser("junit_admin", Role.ADMIN, AccountStatus.ACTIVE, PASS).getId();
        userToken = loginToken("junit_user", PASS);
        adminToken = loginToken("junit_admin", PASS);
        insertVehicle(1, "APPROVED");
    }

    @Test
    public void itv_valida_quedaPendienteConAutorDelToken() throws Exception {
        String json = itvJson().replace("}", ",\"reviewStatus\":\"APPROVED\",\"submittedBy\":999999}");

        String body = postRecord(userToken, vin(1), "itv", json).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("PENDING"));
        assertEquals("PENDING",
                jdbc.queryForObject("SELECT review_status FROM itv WHERE vin_number = ?", String.class, vin(1)));
        assertEquals(userId,
                jdbc.queryForObject("SELECT submitted_by FROM itv WHERE vin_number = ?", Long.class, vin(1)));
    }

    @Test
    public void multa_valida_quedaPendiente() throws Exception {
        postRecord(userToken, vin(1), "fines", fineJson()).andExpect(status().isCreated());

        assertEquals("PENDING",
                jdbc.queryForObject("SELECT review_status FROM fines WHERE vin_number = ?", String.class, vin(1)));
        BigDecimal amount = jdbc.queryForObject("SELECT amount FROM fines WHERE vin_number = ?", BigDecimal.class,
                vin(1));
        assertEquals(0, new BigDecimal("120.50").compareTo(amount));
    }

    @Test
    public void reparacion_valida_quedaPendiente() throws Exception {
        postRecord(userToken, vin(1), "repairs", repairJson()).andExpect(status().isCreated());

        assertEquals("PENDING",
                jdbc.queryForObject("SELECT review_status FROM repairs WHERE vin_number = ?", String.class, vin(1)));
    }

    @Test
    public void otro_valido_quedaPendiente() throws Exception {
        postRecord(userToken, vin(1), "records", otherJson()).andExpect(status().isCreated());

        assertEquals("PENDING",
                jdbc.queryForObject("SELECT review_status FROM others WHERE vin_number = ?", String.class, vin(1)));
    }

    @Test
    public void admin_creaRegistro_quedaAprobadoYAuditado() throws Exception {
        postRecord(adminToken, vin(1), "itv", itvJson()).andExpect(status().isCreated());

        assertEquals("APPROVED",
                jdbc.queryForObject("SELECT review_status FROM itv WHERE vin_number = ?", String.class, vin(1)));
        assertEquals(adminId,
                jdbc.queryForObject("SELECT reviewed_by FROM itv WHERE vin_number = ?", Long.class, vin(1)));
    }

    @Test
    public void sinToken_devuelve401() throws Exception {
        mvc.perform(post("/api/vehicles/" + vin(1) + "/itv").contentType(MediaType.APPLICATION_JSON)
                .content(itvJson())).andExpect(status().isUnauthorized());
    }

    @Test
    public void vehiculoInexistente_devuelve404() throws Exception {
        postRecord(userToken, vin(9), "itv", itvJson()).andExpect(status().isNotFound());
    }

    @Test
    public void vehiculoPendiente_usuarioRecibe404_adminPuede() throws Exception {
        insertVehicle(2, "PENDING");

        postRecord(userToken, vin(2), "itv", itvJson()).andExpect(status().isNotFound());
        postRecord(adminToken, vin(2), "itv", itvJson()).andExpect(status().isCreated());
    }

    @Test
    public void itv_invalida_devuelve400() throws Exception {
        postRecord(userToken, vin(1), "itv", itvJson().replace("\"FAVORABLE\"", "\"\""))
                .andExpect(status().isBadRequest());
        postRecord(userToken, vin(1), "itv",
                itvJson().replace("2024-05-10", LocalDate.now().plusDays(5).toString()))
                .andExpect(status().isBadRequest());
        postRecord(userToken, vin(1), "itv", itvJson().replace("2026-05-10", "2020-01-01"))
                .andExpect(status().isBadRequest());

        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM itv WHERE vin_number = ?", Integer.class, vin(1)));
    }

    @Test
    public void multa_invalida_devuelve400() throws Exception {
        postRecord(userToken, vin(1), "fines", fineJson().replace("120.50", "-5"))
                .andExpect(status().isBadRequest());
        postRecord(userToken, vin(1), "fines", fineJson().replace("F-0001", " "))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void reparacion_invalida_devuelve400() throws Exception {
        postRecord(userToken, vin(1), "repairs", repairJson().replace("Cambio de frenos", " "))
                .andExpect(status().isBadRequest());
        postRecord(userToken, vin(1), "repairs",
                repairJson().replace("2024-02-15", LocalDate.now().plusDays(5).toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void otro_sinDescripcion_devuelve400() throws Exception {
        postRecord(userToken, vin(1), "records", "{\"description\":\"  \"}").andExpect(status().isBadRequest());
    }

    @Test
    public void vinEnMinusculas_seNormaliza() throws Exception {
        postRecord(userToken, vin(1).toLowerCase(), "itv", itvJson()).andExpect(status().isCreated());

        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM itv WHERE vin_number = ?", Integer.class, vin(1)));
    }

    @Test
    public void autor_adjuntaDocumento_adminLoDescarga() throws Exception {
        postRecord(userToken, vin(1), "itv", itvJson()).andExpect(status().isCreated());
        Integer itvId = lastId("itv", "inspection_id", vin(1));

        uploadRecordDocument(userToken, "itvId", itvId, filePdf("acta.pdf")).andExpect(status().isCreated());

        Long docId = jdbc.queryForObject("SELECT id FROM documents WHERE itv_id = ?", Long.class, itvId);
        mvc.perform(get("/api/documents/" + docId + "/download").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());
    }

    @Test
    public void usuarioAjeno_noPuedeAdjuntar_403() throws Exception {
        createUser("junit_other", Role.INDIVIDUAL, AccountStatus.ACTIVE, PASS);
        String otherToken = loginToken("junit_other", PASS);
        postRecord(userToken, vin(1), "fines", fineJson()).andExpect(status().isCreated());
        Integer fineId = lastId("fines", "fine_id", vin(1));

        uploadRecordDocument(otherToken, "fineId", fineId, filePdf("multa.pdf")).andExpect(status().isForbidden());
    }

    @Test
    public void adjuntarARegistroInexistente_devuelve404() throws Exception {
        uploadRecordDocument(adminToken, "repairId", 999999999, filePdf("x.pdf")).andExpect(status().isNotFound());
    }

    @Test
    public void adjuntar_sinDestinoOConDosDestinos_devuelve400() throws Exception {
        mvc.perform(multipart("/api/documents").file(filePdf("a.pdf")).header("Authorization", bearer(adminToken)))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/documents").file(filePdf("a.pdf")).param("vehicleVin", vin(1))
                .param("itvId", "1").header("Authorization", bearer(adminToken)))
                .andExpect(status().isBadRequest());
    }
}