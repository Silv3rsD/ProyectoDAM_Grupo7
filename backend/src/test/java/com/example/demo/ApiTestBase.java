
package com.example.demo;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.sql.DataSource;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.example.demo.model.AccountStatus;
import com.example.demo.model.Role;
import com.example.demo.model.User;
import com.example.demo.repository.UserRepository;

/**
 * Base de las pruebas de integración. Lanza peticiones HTTP reales contra la API
 * (MockMvc con Spring Security) y MySQL. Solo crea y borra datos con prefijo
 * "junit_" (usuarios) y "TESTVIN" (vehículos), y guarda los archivos en una carpeta temporal.
 */
@SpringBootTest
public abstract class ApiTestBase {

    protected static final String PASS = "Prueba12345";

    private static final Path STORAGE_DIR = createStorageDir();

    private static Path createStorageDir() {
        try {
            return Files.createTempDirectory("autentifpcar-test-storage");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @DynamicPropertySource
    static void storageProperties(DynamicPropertyRegistry registry) {
        registry.add("app.storage.root", () -> STORAGE_DIR.toString());
    }

    @Autowired
    protected WebApplicationContext context;

    @Autowired
    protected DataSource dataSource;

    @Autowired
    protected UserRepository users;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    protected MockMvc mvc;
    protected JdbcTemplate jdbc;

    @BeforeEach
    protected void setUpMvc() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        jdbc = new JdbcTemplate(dataSource);
        cleanTestData();
    }

    @AfterEach
    protected void tearDownData() {
        cleanTestData();
    }

    /** Borra solo los datos de prueba, respetando el orden de las claves foráneas. */
    protected void cleanTestData() {
        jdbc.update("DELETE FROM documents WHERE uploader_user_id IN "
                + "(SELECT id FROM users WHERE username LIKE 'junit\\_%')");
        for (String table : new String[] { "itv", "fines", "repairs", "others" }) {
            jdbc.update("DELETE FROM " + table + " WHERE vin_number LIKE 'ZZT%' OR vin_number LIKE 'TESTVIN%'");
        }
        jdbc.update("DELETE FROM vehicles WHERE vin_number LIKE 'TESTVIN%' OR vin_number LIKE 'ZZT%'");
        jdbc.update("DELETE FROM technician_profiles WHERE user_id IN "
                + "(SELECT id FROM users WHERE username LIKE 'junit\\_%')");
        jdbc.update("DELETE FROM users WHERE username LIKE 'junit\\_%'");
    }

    // ---------- utilidades ----------

    protected ResultActions postJson(String url, String json) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected User createUser(String username, Role role, AccountStatus status, String rawPassword) {
        User user = new User(username, username + "@test.local", passwordEncoder.encode(rawPassword), role);
        user.setAccountStatus(status);
        return users.save(user);
    }

    /** Inicia sesión (debe dar 200) y devuelve el JWT. */
    protected String loginToken(String username, String password) throws Exception {
        String body = postJson("/api/auth/login",
                "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}")
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        Matcher m = Pattern.compile("\"token\"\\s*:\\s*\"([^\"]+)\"").matcher(body);
        if (!m.find()) {
            throw new AssertionError("La respuesta de login no contiene token: " + body);
        }
        return m.group(1);
    }

    protected String bearer(String token) {
        return "Bearer " + token;
    }

    protected static MockMultipartFile pdf(String filename) {
        return new MockMultipartFile("documents", filename, "application/pdf",
                "%PDF-1.4 prueba".getBytes(StandardCharsets.US_ASCII));
    }

    /** Registro de técnico (multipart): parte "data" en JSON y los documentos indicados. */
    protected ResultActions registerTechnician(String username, MockMultipartFile... documents) throws Exception {
        String json = "{\"username\":\"" + username + "\",\"email\":\"" + username + "@test.local\","
                + "\"password\":\"" + PASS + "\",\"workshopName\":\"Taller Test\","
                + "\"accreditationNumber\":\"ACR-TEST\"}";

        MockMultipartHttpServletRequestBuilder request = multipart("/api/auth/register/technician")
                .file(new MockMultipartFile("data", "", MediaType.APPLICATION_JSON_VALUE, json.getBytes(UTF_8)));

        for (MockMultipartFile document : documents) {
            request.file(document);
        }

        return mvc.perform(request);
    }

    protected Long userId(String username) {
        return users.findByUsernameOrEmail(username, username).orElseThrow().getId();
    }
}
