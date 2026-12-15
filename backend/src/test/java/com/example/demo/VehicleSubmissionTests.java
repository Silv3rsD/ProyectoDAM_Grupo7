package com.example.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import com.example.demo.model.AccountStatus;
import com.example.demo.model.Role;

/** Iteración 5 (parte 1): propuesta de vehículos nuevos y adjuntar documentos. */
public class VehicleSubmissionTests extends VehicleTestBase {

    private Long userId;
    private String userToken;

    @BeforeEach
    public void prepararUsuario() throws Exception {
        userId = createUser("junit_user", Role.INDIVIDUAL, AccountStatus.ACTIVE, PASS).getId();
        userToken = loginToken("junit_user", PASS);
    }

    @Test
    public void usuario_proponeVehiculo_quedaPendienteConAutorDelToken() throws Exception {
        String body = proposeVehicle(userToken, vin(1), plate(1)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("PENDING"));
        assertEquals("PENDING",
                jdbc.queryForObject("SELECT review_status FROM vehicles WHERE vin_number = ?", String.class, vin(1)));
        assertEquals(userId,
                jdbc.queryForObject("SELECT created_by FROM vehicles WHERE vin_number = ?", Long.class, vin(1)));
    }

    @Test
    public void vehiculoPendiente_noApareceEnLaBusquedaPublica() throws Exception {
        proposeVehicle(userToken, vin(1), plate(1)).andExpect(status().isCreated());

        mvc.perform(get("/api/public/vehicles/plate/" + plate(1))).andExpect(status().isNotFound());
    }

    @Test
    public void cliente_noPuedeImponerAutorNiEstado() throws Exception {
        String json = vehicleJson(vin(1), plate(1)).replace("}",
                ",\"reviewStatus\":\"APPROVED\",\"createdBy\":999999,\"reviewedBy\":1}");

        mvc.perform(post("/api/vehicles").header("Authorization", bearer(userToken))
                .contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isCreated());

        assertEquals("PENDING",
                jdbc.queryForObject("SELECT review_status FROM vehicles WHERE vin_number = ?", String.class, vin(1)));
        assertEquals(userId,
                jdbc.queryForObject("SELECT created_by FROM vehicles WHERE vin_number = ?", Long.class, vin(1)));
    }

    @Test
    public void vinYMatricula_seGuardanEnMayusculas() throws Exception {
        proposeVehicle(userToken, vin(1).toLowerCase(), plate(1).toLowerCase()).andExpect(status().isCreated());

        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM vehicles WHERE vin_number = ? AND license_plate = ?",
                Integer.class, vin(1), plate(1)));
    }

    @Test
    public void vinDuplicado_devuelve409() throws Exception {
        proposeVehicle(userToken, vin(1), plate(1)).andExpect(status().isCreated());

        proposeVehicle(userToken, vin(1), plate(2)).andExpect(status().isConflict());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM vehicles WHERE vin_number = ?", Integer.class,
                vin(1)));
    }

    @Test
    public void matriculaDuplicada_devuelve409() throws Exception {
        proposeVehicle(userToken, vin(1), plate(1)).andExpect(status().isCreated());

        proposeVehicle(userToken, vin(2), plate(1)).andExpect(status().isConflict());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM vehicles WHERE vin_number = ?", Integer.class,
                vin(2)));
    }

    @Test
    public void vinInvalido_devuelve400() throws Exception {
        proposeVehicle(userToken, "ZZT0000000000001", plate(1)).andExpect(status().isBadRequest()); // 16 caracteres
        proposeVehicle(userToken, "ZZTI0000000000001".substring(0, 17), plate(1)).andExpect(status().isBadRequest()); // contiene I
    }

    @Test
    public void matriculaInvalida_devuelve400() throws Exception {
        proposeVehicle(userToken, vin(1), "!!").andExpect(status().isBadRequest());
    }

    @Test
    public void anoFuturoOKilometrajeNegativo_devuelve400() throws Exception {
        String futuro = vehicleJson(vin(1), plate(1)).replace("2021", "2999");
        String negativo = vehicleJson(vin(1), plate(1)).replace("45000", "-5");

        mvc.perform(post("/api/vehicles").header("Authorization", bearer(userToken))
                .contentType(MediaType.APPLICATION_JSON).content(futuro)).andExpect(status().isBadRequest());
        mvc.perform(post("/api/vehicles").header("Authorization", bearer(userToken))
                .contentType(MediaType.APPLICATION_JSON).content(negativo)).andExpect(status().isBadRequest());
    }

    @Test
    public void sinToken_devuelve401() throws Exception {
        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON)
                .content(vehicleJson(vin(1), plate(1)))).andExpect(status().isUnauthorized());
    }

    @Test
    public void tecnicoActivo_tambienPuedeProponer() throws Exception {
        createUser("junit_tecnico", Role.TECHNICIAN, AccountStatus.ACTIVE, PASS);
        String token = loginToken("junit_tecnico", PASS);

        proposeVehicle(token, vin(1), plate(1)).andExpect(status().isCreated());
    }

    @Test
    public void admin_creaVehiculo_quedaAprobadoYVisible() throws Exception {
        Long adminId = createUser("junit_admin", Role.ADMIN, AccountStatus.ACTIVE, PASS).getId();
        String adminToken = loginToken("junit_admin", PASS);

        String body = proposeVehicle(adminToken, vin(1), plate(1)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("APPROVED"));
        assertEquals(adminId,
                jdbc.queryForObject("SELECT reviewed_by FROM vehicles WHERE vin_number = ?", Long.class, vin(1)));
        mvc.perform(get("/api/public/vehicles/plate/" + plate(1))).andExpect(status().isOk());
    }

    @Test
    public void autor_adjuntaDocumentoASuVehiculo_yElAdminPuedeDescargarlo() throws Exception {
        proposeVehicle(userToken, vin(1), plate(1)).andExpect(status().isCreated());

        uploadVehicleDocument(userToken, vin(1), filePdf("ficha.pdf")).andExpect(status().isCreated());

        Long docId = jdbc.queryForObject("SELECT id FROM documents WHERE vehicle_vin = ?", Long.class, vin(1));
        createUser("junit_admin", Role.ADMIN, AccountStatus.ACTIVE, PASS);
        String adminToken = loginToken("junit_admin", PASS);
        mvc.perform(get("/api/documents/" + docId + "/download").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());
    }

    @Test
    public void usuarioAjeno_noPuedeAdjuntarDocumentos_403() throws Exception {
        proposeVehicle(userToken, vin(1), plate(1)).andExpect(status().isCreated());
        createUser("junit_otro", Role.INDIVIDUAL, AccountStatus.ACTIVE, PASS);
        String otroToken = loginToken("junit_otro", PASS);

        uploadVehicleDocument(otroToken, vin(1), filePdf("ficha.pdf")).andExpect(status().isForbidden());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM documents WHERE vehicle_vin = ?", Integer.class,
                vin(1)));
    }

    @Test
    public void adjuntarDocumento_aVehiculoInexistente_404() throws Exception {
        uploadVehicleDocument(userToken, vin(9), filePdf("ficha.pdf")).andExpect(status().isNotFound());
    }

    @Test
    public void adjuntarDocumento_deTipoNoPermitido_400() throws Exception {
        proposeVehicle(userToken, vin(1), plate(1)).andExpect(status().isCreated());
        MockMultipartFile txt = new MockMultipartFile("file", "nota.txt", "text/plain", "hola".getBytes());

        uploadVehicleDocument(userToken, vin(1), txt).andExpect(status().isBadRequest());
    }

    @Test
    public void adjuntarDocumento_sinToken_401() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/api/documents")
                .file(filePdf("ficha.pdf")).param("vehicleVin", vin(1))).andExpect(status().isUnauthorized());
    }
}