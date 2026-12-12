
package com.example.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.example.demo.model.AccountStatus;
import com.example.demo.model.Role;
import com.example.demo.model.User;

/** Iteración 4 (parte 2): creación de administradores y revisión de técnicos. */
public class AdminTechnicianReviewTests extends ApiTestBase {

    private Long adminId;
    private Long technicianId;
    private String adminToken;

    @BeforeEach
    public void prepararDatos() throws Exception {
        adminId = createUser("junit_admin", Role.ADMIN, AccountStatus.ACTIVE, PASS).getId();
        registerTechnician("junit_taller", pdf("acreditacion.pdf")).andExpect(status().isCreated());
        technicianId = userId("junit_taller");
        adminToken = loginToken("junit_admin", PASS);
    }

    private org.springframework.test.web.servlet.ResultActions decide(String token, String json) throws Exception {
        return mvc.perform(patch("/api/admin/technicians/" + technicianId + "/decision")
                .header("Authorization", bearer(token)).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    public void admin_listaLasSolicitudesPendientes() throws Exception {
        String body = mvc.perform(get("/api/admin/technicians").param("status", "PENDING")
                .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("junit_taller"));
    }

    @Test
    public void admin_veElDetalleConLosMetadatosDeLosDocumentos() throws Exception {
        String body = mvc.perform(get("/api/admin/technicians/" + technicianId)
                .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("acreditacion.pdf"));
        assertTrue(body.contains("ACR-TEST"));
    }

    @Test
    public void usuarioNoAdmin_noPuedeVerLasSolicitudes() throws Exception {
        createUser("junit_user", Role.INDIVIDUAL, AccountStatus.ACTIVE, PASS);
        String token = loginToken("junit_user", PASS);

        mvc.perform(get("/api/admin/technicians").header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    public void anonimo_noPuedeVerLasSolicitudes() throws Exception {
        mvc.perform(get("/api/admin/technicians")).andExpect(status().isUnauthorized());
    }

    @Test
    public void rechazarSinMotivo_devuelve400() throws Exception {
        decide(adminToken, "{\"decision\":\"REJECTED\"}").andExpect(status().isBadRequest());

        assertEquals(AccountStatus.PENDING, users.findById(technicianId).orElseThrow().getAccountStatus());
    }

    @Test
    public void rechazarConMotivo_guardaMotivoAdminYFecha_yBloqueaElAcceso() throws Exception {
        decide(adminToken, "{\"decision\":\"REJECTED\",\"note\":\"Documento ilegible\"}").andExpect(status().isOk());

        User technician = users.findById(technicianId).orElseThrow();
        assertEquals(AccountStatus.REJECTED, technician.getAccountStatus());
        assertEquals("Documento ilegible", jdbc.queryForObject(
                "SELECT review_note FROM technician_profiles WHERE user_id = ?", String.class, technicianId));
        assertEquals(adminId, jdbc.queryForObject(
                "SELECT reviewed_by FROM technician_profiles WHERE user_id = ?", Long.class, technicianId));
        assertTrue(jdbc.queryForObject("SELECT reviewed_at IS NOT NULL FROM technician_profiles WHERE user_id = ?",
                Boolean.class, technicianId));

        postJson("/api/auth/login", "{\"username\":\"junit_taller\",\"password\":\"" + PASS + "\"}")
                .andExpect(status().isForbidden());
    }

    @Test
    public void aprobar_activaLaCuenta_yElTecnicoYaPuedeIniciarSesion() throws Exception {
        decide(adminToken, "{\"decision\":\"APPROVED\"}").andExpect(status().isOk());

        assertEquals(AccountStatus.ACTIVE, users.findById(technicianId).orElseThrow().getAccountStatus());
        assertTrue(loginToken("junit_taller", PASS).length() > 20);
    }

    @Test
    public void decidirDosVeces_devuelve409() throws Exception {
        decide(adminToken, "{\"decision\":\"APPROVED\"}").andExpect(status().isOk());

        decide(adminToken, "{\"decision\":\"REJECTED\",\"note\":\"Otra vez\"}").andExpect(status().isConflict());
    }

    @Test
    public void usuarioNoAdmin_noPuedeDecidir() throws Exception {
        createUser("junit_user", Role.INDIVIDUAL, AccountStatus.ACTIVE, PASS);
        String token = loginToken("junit_user", PASS);

        decide(token, "{\"decision\":\"APPROVED\"}").andExpect(status().isForbidden());

        assertEquals(AccountStatus.PENDING, users.findById(technicianId).orElseThrow().getAccountStatus());
    }

    @Test
    public void admin_puedeCrearOtroAdmin() throws Exception {
        String json = "{\"username\":\"junit_admin2\",\"email\":\"junit_admin2@test.local\",\"password\":\"" + PASS
                + "\"}";
        mvc.perform(post("/api/admin/users/admins").header("Authorization", bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isCreated());

        User created = users.findByUsernameOrEmail("junit_admin2", "junit_admin2").orElseThrow();
        assertEquals(Role.ADMIN, created.getRole());
        assertEquals(AccountStatus.ACTIVE, created.getAccountStatus());
    }

    @Test
    public void usuarioNoAdmin_noPuedeCrearAdmins() throws Exception {
        createUser("junit_user", Role.INDIVIDUAL, AccountStatus.ACTIVE, PASS);
        String token = loginToken("junit_user", PASS);
        String json = "{\"username\":\"junit_admin3\",\"email\":\"junit_admin3@test.local\",\"password\":\"" + PASS
                + "\"}";

        mvc.perform(post("/api/admin/users/admins").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isForbidden());

        assertTrue(users.findByUsernameOrEmail("junit_admin3", "junit_admin3").isEmpty());
    }
}
