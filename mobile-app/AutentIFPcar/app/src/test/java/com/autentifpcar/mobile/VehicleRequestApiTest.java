
package com.autentifpcar.mobile;

import static org.junit.Assert.*;

import com.autentifpcar.mobile.api.VehicleRequestApi;

import org.json.JSONException;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.TimeUnit;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

public class VehicleRequestApiTest {

    private static final String VIN =
            "WVWZZZ1JZXW000001";

    private MockWebServer server;
    private VehicleRequestApi api;

    @Before
    public void preparar() throws Exception {
        server = new MockWebServer();
        server.start();

        // El ContentResolver no se utiliza al crear el vehículo.
        api = new VehicleRequestApi(
                server.url("/").toString(),
                null
        );
    }

    @After
    public void limpiar() throws Exception {
        server.shutdown();
    }

    @Test
    public void creaVehiculoConTokenYDatosCorrectos()
            throws Exception {

        server.enqueue(
                new MockResponse()
                        .setResponseCode(201)
                        .setBody(
                                "{\"vin\":\"" + VIN
                                        + "\",\"reviewStatus\":\"PENDING\"}"
                        )
        );

        VehicleRequestApi.CreateResult result =
                api.createVehicle(
                        "token-prueba",
                        "1234ABC",
                        VIN,
                        "Toyota",
                        "Corolla",
                        2020,
                        45000
                );

        assertEquals(VIN, result.getVin());
        assertEquals("PENDING", result.getReviewStatus());

        RecordedRequest request =
                server.takeRequest(1, TimeUnit.SECONDS);

        assertNotNull(request);
        assertEquals("POST", request.getMethod());
        assertEquals("/api/vehicles", request.getPath());

        assertEquals(
                "Bearer token-prueba",
                request.getHeader("Authorization")
        );

        JSONObject json = new JSONObject(
                request.getBody().readUtf8()
        );

        assertEquals(VIN, json.getString("vin"));
        assertEquals(
                "1234ABC",
                json.getString("licensePlate")
        );
        assertEquals("Toyota", json.getString("brand"));
        assertEquals("Corolla", json.getString("model"));
        assertEquals(
                2020,
                json.getInt("manufacturingYear")
        );
        assertEquals(
                45000,
                json.getInt("currentMileage")
        );
    }

    @Test
    public void vehiculoDuplicadoDevuelve409()
            throws Exception {

        server.enqueue(
                new MockResponse().setResponseCode(409)
        );

        try {
            api.createVehicle(
                    "token-prueba",
                    "1234ABC",
                    VIN,
                    "Toyota",
                    "Corolla",
                    2020,
                    45000
            );

            fail("Se esperaba un conflicto HTTP 409");

        } catch (VehicleRequestApi.HttpException error) {
            assertEquals(409, error.getStatusCode());
        }
    }

    @Test(expected = JSONException.class)
    public void rechazaRespuestaConVinDiferente()
            throws Exception {

        server.enqueue(
                new MockResponse()
                        .setResponseCode(201)
                        .setBody(
                                "{"
                                        + "\"vin\":\"OTROVIN1234567890\","
                                        + "\"reviewStatus\":\"PENDING\""
                                        + "}"
                        )
        );

        api.createVehicle(
                "token-prueba",
                "1234ABC",
                VIN,
                "Toyota",
                "Corolla",
                2020,
                45000
        );
    }
}
