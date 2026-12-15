
package com.example.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import com.example.demo.model.AccountStatus;
import com.example.demo.model.Role;
import com.example.demo.model.User;

/** Iteración 1: registro individual libre, login con JWT y retirada de la verificación de correo. */
public class AuthFlowTests extends ApiTestBase {

    private String registerJson(String username) {
        return "{\"username\":\"" + username + "\",\"email\":\"" + username + "@test.local\",\"password\":\""
                + PASS + "\"}";
    }

    @Test
    public void registroIndividual_creaCuentaActivaConHashBCrypt() throws Exception {
        postJson("/api/auth/register", registerJson("junit_ind1")).andExpect(status().isCreated());

        User user = users.findByUsernameOrEmail("junit_ind1", "junit_ind1").orElseThrow();
        assertEquals(Role.INDIVIDUAL, user.getRole());
        assertEquals(AccountStatus.ACTIVE, user.getAccountStatus());
        assertNotEquals(PASS, user.getPasswordHash());
        assertTrue(user.getPasswordHash().startsWith("$2"));
    }

    @Test
    public void registro_ignoraElRolEnviadoPorElCliente() throws Exception {
        String json = "{\"username\":\"junit_ind2\",\"email\":\"junit_ind2@test.local\",\"password\":\"" + PASS
                + "\",\"role\":\"ADMIN\"}";
        postJson("/api/auth/register", json).andExpect(status().isCreated());

        assertEquals(Role.INDIVIDUAL,
                users.findByUsernameOrEmail("junit_ind2", "junit_ind2").orElseThrow().getRole());
    }

    @Test
    public void registro_usernameDuplicado_devuelve409() throws Exception {
        postJson("/api/auth/register", registerJson("junit_dup1")).andExpect(status().isCreated());
        postJson("/api/auth/register", registerJson("junit_dup1")).andExpect(status().isConflict());
    }

    @Test
    public void registro_emailDuplicado_devuelve409() throws Exception {
        postJson("/api/auth/register", registerJson("junit_mail1")).andExpect(status().isCreated());
        String json = "{\"username\":\"junit_mail2\",\"email\":\"junit_mail1@test.local\",\"password\":\"" + PASS
                + "\"}";
        postJson("/api/auth/register", json).andExpect(status().isConflict());
        assertTrue(users.findByUsernameOrEmail("junit_mail2", "junit_mail2").isEmpty());
    }

    @Test
    public void registro_passwordCorta_devuelve400() throws Exception {
        String json = "{\"username\":\"junit_corta\",\"email\":\"junit_corta@test.local\",\"password\":\"corta\"}";
        postJson("/api/auth/register", json).andExpect(status().isBadRequest());
        assertTrue(users.findByUsernameOrEmail("junit_corta", "junit_corta").isEmpty());
    }

    @Test
    public void login_inmediatoTrasRegistro_devuelveTokenSinVerificarCorreo() throws Exception {
        postJson("/api/auth/register", registerJson("junit_login1")).andExpect(status().isCreated());

        String token = loginToken("junit_login1", PASS);
        assertTrue(token.length() > 20);
    }

    @Test
    public void login_passwordIncorrecta_devuelve401() throws Exception {
        postJson("/api/auth/register", registerJson("junit_login2")).andExpect(status().isCreated());

        postJson("/api/auth/login", "{\"username\":\"junit_login2\",\"password\":\"Incorrecta999\"}")
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void login_cuentaPendiente_devuelve403() throws Exception {
        createUser("junit_pend1", Role.TECHNICIAN, AccountStatus.PENDING, PASS);

        postJson("/api/auth/login", "{\"username\":\"junit_pend1\",\"password\":\"" + PASS + "\"}")
                .andExpect(status().isForbidden());
    }

    @Test
    public void login_cuentaRechazada_devuelve403() throws Exception {
        createUser("junit_rech1", Role.TECHNICIAN, AccountStatus.REJECTED, PASS);

        postJson("/api/auth/login", "{\"username\":\"junit_rech1\",\"password\":\"" + PASS + "\"}")
                .andExpect(status().isForbidden());
    }

    @Test
    public void me_conToken_devuelveLosDatosDelUsuario() throws Exception {
        postJson("/api/auth/register", registerJson("junit_me1")).andExpect(status().isCreated());
        String token = loginToken("junit_me1", PASS);

        String body = mvc.perform(get("/api/auth/me").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(body.contains("junit_me1"));
    }

    @Test
    public void me_sinToken_devuelve401() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    public void verificacionDeCorreo_yaNoExiste() throws Exception {
        mvc.perform(get("/api/auth/verify").param("token", "cualquiera"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    public void login_conUsername_devuelveToken() throws Exception {
        postJson("/api/auth/register", registerJson("junit_userlogin"))
                .andExpect(status().isCreated());

        String token = loginToken("junit_userlogin", PASS);

        assertTrue(token.length() > 20);
    }

    @Test
    public void login_conEmail_devuelveToken() throws Exception {
        postJson("/api/auth/register", registerJson("junit_emaillogin"))
                .andExpect(status().isCreated());

        String token = loginToken("junit_emaillogin@test.local", PASS);

        assertTrue(token.length() > 20);
    }
}
