
package com.example.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.example.demo.model.AccountStatus;
import com.example.demo.model.Role;
import com.example.demo.model.User;

/** Iteración 4 (parte 1): alta de técnico con documentos y validación de archivos. */
public class TechnicianRegistrationTests extends ApiTestBase {

    @Test
    public void registroValido_creaTecnicoPendienteConPerfilYDocumento() throws Exception {
        registerTechnician("junit_tec1", pdf("acreditacion.pdf")).andExpect(status().isCreated());

        User user = users.findByUsernameOrEmail("junit_tec1", "junit_tec1").orElseThrow();
        assertEquals(Role.TECHNICIAN, user.getRole());
        assertEquals(AccountStatus.PENDING, user.getAccountStatus());

        Integer profiles = jdbc.queryForObject("SELECT COUNT(*) FROM technician_profiles WHERE user_id = ?",
                Integer.class, user.getId());
        Integer documents = jdbc.queryForObject("SELECT COUNT(*) FROM documents WHERE technician_user_id = ?",
                Integer.class, user.getId());
        assertEquals(1, profiles);
        assertEquals(1, documents);
    }

    @Test
    public void registro_tipoNoPermitido_devuelve400_yNoCreaElUsuario() throws Exception {
        MockMultipartFile txt = new MockMultipartFile("documents", "nota.txt", "text/plain", "hola".getBytes());

        registerTechnician("junit_tec2", txt).andExpect(status().isBadRequest());

        assertTrue(users.findByUsernameOrEmail("junit_tec2", "junit_tec2").isEmpty());
    }

    @Test
    public void registro_extensionQueNoCoincideConElContenido_devuelve400() throws Exception {
        MockMultipartFile falso = new MockMultipartFile("documents", "foto.png", "image/png",
                "%PDF-1.4 prueba".getBytes());

        registerTechnician("junit_tec3", falso).andExpect(status().isBadRequest());

        assertTrue(users.findByUsernameOrEmail("junit_tec3", "junit_tec3").isEmpty());
    }

    @Test
    public void registro_archivoDemasiadoGrande_devuelve413_yNoCreaElUsuario() throws Exception {
        MockMultipartFile grande = new MockMultipartFile("documents", "grande.pdf", "application/pdf",
                new byte[11 * 1024 * 1024]);

        registerTechnician("junit_tec4", grande).andExpect(status().is(413));

        assertTrue(users.findByUsernameOrEmail("junit_tec4", "junit_tec4").isEmpty());
    }

    @Test
    public void registro_archivoVacio_devuelve400() throws Exception {
        MockMultipartFile vacio = new MockMultipartFile("documents", "vacio.pdf", "application/pdf", new byte[0]);

        registerTechnician("junit_tec5", vacio).andExpect(status().isBadRequest());

        assertTrue(users.findByUsernameOrEmail("junit_tec5", "junit_tec5").isEmpty());
    }

    @Test
    public void registro_sinDocumentos_devuelve400() throws Exception {
        registerTechnician("junit_tec6").andExpect(status().isBadRequest());

        assertTrue(users.findByUsernameOrEmail("junit_tec6", "junit_tec6").isEmpty());
    }

    @Test
    public void registro_usernameDuplicado_devuelve409() throws Exception {
        registerTechnician("junit_tec7", pdf("a.pdf")).andExpect(status().isCreated());

        registerTechnician("junit_tec7", pdf("a.pdf")).andExpect(status().isConflict());
    }

    @Test
    public void registro_nombreConRuta_seGuardaSoloConElNombreDelArchivo() throws Exception {
        registerTechnician("junit_tec8", pdf("../../evil.pdf")).andExpect(status().isCreated());

        String name = jdbc.queryForObject("SELECT original_filename FROM documents WHERE technician_user_id = ?",
                String.class, userId("junit_tec8"));
        assertEquals("evil.pdf", name);
    }

    @Test
    public void tecnicoPendiente_noPuedeIniciarSesion() throws Exception {
        registerTechnician("junit_tec9", pdf("a.pdf")).andExpect(status().isCreated());

        postJson("/api/auth/login", "{\"username\":\"junit_tec9\",\"password\":\"" + PASS + "\"}")
                .andExpect(status().isForbidden());
    }
}
