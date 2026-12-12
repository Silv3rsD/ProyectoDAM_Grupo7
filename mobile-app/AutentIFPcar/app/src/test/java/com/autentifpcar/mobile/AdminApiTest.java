package com.autentifpcar.mobile;

import static org.junit.Assert.*;

import com.autentifpcar.mobile.api.AdminApi;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

public class AdminApiTest {

    private MockWebServer server;
    private AdminApi api;

    @Before
    public void preparar() throws Exception {
        server = new MockWebServer();
        server.start();

        api = new AdminApi(
                server.url("/").toString()
        );
    }

    @After
    public void limpiar() throws Exception {
        server.shutdown();
    }

    @Test
    public void listaTecnicosPendientes()
            throws Exception {

        server.enqueue(
                new MockResponse()
                        .setResponseCode(200)
                        .setBody(
                                "[{\"userId\":5,"
                                        + "\"username\":\"tecnico1\","
                                        + "\"accountStatus\":\"PENDING\"}]"
                        )
        );

        JSONArray result =
                api.getTechnicians("token-admin");

        assertEquals(1, result.length());
        assertEquals(
                "tecnico1",
                result.getJSONObject(0).getString("username")
        );

        RecordedRequest request =
                server.takeRequest(1, TimeUnit.SECONDS);

        assertNotNull(request);

        assertEquals(
                "/api/admin/technicians?status=PENDING",
                request.getPath()
        );

        assertEquals(
                "Bearer token-admin",
                request.getHeader("Authorization")
        );
    }

    @Test
    public void listaVehiculosEHistorialesPendientes()
            throws Exception {

        server.enqueue(
                new MockResponse()
                        .setResponseCode(200)
                        .setBody("[]")
        );

        server.enqueue(
                new MockResponse()
                        .setResponseCode(200)
                        .setBody("[]")
        );

        assertEquals(
                0,
                api.getVehicles("token-admin").length()
        );

        assertEquals(
                0,
                api.getRecords("token-admin").length()
        );

        RecordedRequest vehicles =
                server.takeRequest(1, TimeUnit.SECONDS);

        RecordedRequest records =
                server.takeRequest(1, TimeUnit.SECONDS);

        assertNotNull(vehicles);
        assertNotNull(records);

        assertEquals(
                "/api/admin/vehicles?status=PENDING",
                vehicles.getPath()
        );

        assertEquals(
                "/api/admin/records?status=PENDING",
                records.getPath()
        );
    }

    @Test
    public void consultaDetalleDeVehiculo()
            throws Exception {

        server.enqueue(
                new MockResponse()
                        .setResponseCode(200)
                        .setBody(
                                "{"
                                        + "\"vin\":\"WVWZZZ1JZXW000001\","
                                        + "\"reviewStatus\":\"PENDING\","
                                        + "\"documents\":[]"
                                        + "}"
                        )
        );

        JSONObject detail = api.getDetail(
                "/api/admin/vehicles/WVWZZZ1JZXW000001",
                "token-admin"
        );

        assertEquals(
                "PENDING",
                detail.getString("reviewStatus")
        );
        assertEquals(
                0,
                detail.getJSONArray("documents").length()
        );
    }

    @Test
    public void aprobarVehiculoEnviaPatch()
            throws Exception {

        server.enqueue(
                new MockResponse()
                        .setResponseCode(200)
                        .setBody("{}")
        );

        api.review(
                "/api/admin/vehicles/WVWZZZ1JZXW000001",
                "token-admin",
                "APPROVED",
                null
        );

        RecordedRequest request =
                server.takeRequest(1, TimeUnit.SECONDS);

        assertNotNull(request);
        assertEquals("PATCH", request.getMethod());

        assertEquals(
                "/api/admin/vehicles/"
                        + "WVWZZZ1JZXW000001/decision",
                request.getPath()
        );

        assertEquals(
                "Bearer token-admin",
                request.getHeader("Authorization")
        );

        JSONObject json = new JSONObject(
                request.getBody().readUtf8()
        );

        assertEquals(
                "APPROVED",
                json.getString("decision")
        );
        assertTrue(json.isNull("note"));
    }

    @Test
    public void rechazarTecnicoEnviaMotivo()
            throws Exception {

        server.enqueue(
                new MockResponse()
                        .setResponseCode(200)
                        .setBody("{}")
        );

        api.review(
                "/api/admin/technicians/5",
                "token-admin",
                "REJECTED",
                "Acreditación insuficiente"
        );

        RecordedRequest request =
                server.takeRequest(1, TimeUnit.SECONDS);

        assertNotNull(request);
        assertEquals("PATCH", request.getMethod());

        assertEquals(
                "/api/admin/technicians/5/decision",
                request.getPath()
        );

        JSONObject json = new JSONObject(
                request.getBody().readUtf8()
        );

        assertEquals(
                "REJECTED",
                json.getString("decision")
        );

        assertEquals(
                "Acreditación insuficiente",
                json.getString("note")
        );
    }

    @Test
    public void accesoDenegadoDevuelveError403()
            throws Exception {

        server.enqueue(
                new MockResponse().setResponseCode(403)
        );

        try {
            api.getTechnicians("token-sin-permisos");

            fail("Se esperaba HTTP 403");

        } catch (IOException error) {

            assertTrue(
                    error.getMessage().contains("403")
            );
        }
    }

    @Test
    public void descargaDocumentoPrivado()
            throws Exception {

        server.enqueue(
                new MockResponse()
                        .setResponseCode(200)
                        .setBody("Documento de prueba")
        );

        byte[] content = api.downloadDocument(
                7L,
                "token-admin"
        );

        assertArrayEquals(
                "Documento de prueba".getBytes(
                        StandardCharsets.UTF_8
                ),
                content
        );

        RecordedRequest request =
                server.takeRequest(1, TimeUnit.SECONDS);

        assertNotNull(request);

        assertEquals(
                "/api/documents/7/download",
                request.getPath()
        );

        assertEquals(
                "Bearer token-admin",
                request.getHeader("Authorization")
        );
    }
}