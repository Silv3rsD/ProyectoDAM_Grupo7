package com.example.demo;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

import com.example.demo.model.AccountStatus;
import com.example.demo.model.Role;

/** Iteración 3: los documentos nunca son públicos; solo ADMIN o quien los subió. */
public class DocumentStorageTests extends ApiTestBase {

    private Long technicianId;
    private Long documentId;
    private String adminToken;

    @BeforeEach
    public void prepararDocumento() throws Exception {
        createUser("junit_admin", Role.ADMIN, AccountStatus.ACTIVE, PASS);
        registerTechnician("junit_taller", pdf("acreditacion.pdf")).andExpect(status().isCreated());

        technicianId = userId("junit_taller");
        documentId = jdbc.queryForObject("SELECT id FROM documents WHERE technician_user_id = ? ORDER BY id LIMIT 1",
                Long.class, technicianId);
        adminToken = loginToken("junit_admin", PASS);
    }

    @Test
    public void sinToken_devuelve401() throws Exception {
        mvc.perform(get("/api/documents/" + documentId)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/documents/" + documentId + "/download")).andExpect(status().isUnauthorized());
    }

    @Test
    public void documentoInexistente_devuelve404() throws Exception {
        mvc.perform(get("/api/documents/999999999").header("Authorization", bearer(adminToken)))
                .andExpect(status().isNotFound());
    }

    @Test
    public void admin_puedeDescargarElDocumento() throws Exception {
        MockHttpServletResponse response = mvc
                .perform(get("/api/documents/" + documentId + "/download").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andReturn().getResponse();

        assertArrayEquals("%PDF-1.4 prueba".getBytes(StandardCharsets.US_ASCII), response.getContentAsByteArray());
        assertEquals("application/pdf", response.getContentType());
        assertEquals("nosniff", response.getHeader("X-Content-Type-Options"));
    }

    @Test
    public void quienLoSubio_puedeDescargarlo() throws Exception {
        // El técnico está PENDING y no puede entrar; se activa solo para probar el permiso de autor.
        jdbc.update("UPDATE users SET account_status = 'ACTIVE' WHERE id = ?", technicianId);
        String token = loginToken("junit_taller", PASS);

        mvc.perform(get("/api/documents/" + documentId + "/download").header("Authorization", bearer(token)))
                .andExpect(status().isOk());
    }

    @Test
    public void otroUsuario_recibe403() throws Exception {
        createUser("junit_otro", Role.INDIVIDUAL, AccountStatus.ACTIVE, PASS);
        String token = loginToken("junit_otro", PASS);

        mvc.perform(get("/api/documents/" + documentId + "/download").header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/documents/" + documentId).header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    public void metadatos_noExponenRutasNiHashes() throws Exception {
        String body = mvc.perform(get("/api/documents/" + documentId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("acreditacion.pdf"));
        assertFalse(body.contains("storageKey"));
        assertFalse(body.contains("storage_key"));
        assertFalse(body.contains("sha256"));
    }
}