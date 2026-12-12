package com.autentifpcar.mobile;

import static org.junit.Assert.*;

import com.autentifpcar.mobile.api.VehicleApi;

import org.json.JSONException;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.TimeUnit;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

public class VehicleApiTest {

    private MockWebServer server;
    private VehicleApi api;

    @Before
    public void preparar() throws Exception {
        server = new MockWebServer();
        server.start();

        api = new VehicleApi(
                server.url("/").toString()
        );
    }

    @After
    public void limpiar() throws Exception {
        server.shutdown();
    }

    @Test
    public void encuentraVehiculoPorMatricula()
            throws Exception {

        server.enqueue(
                new MockResponse()
                        .setResponseCode(200)
                        .setBody(
                                "{"
                                        + "\"vin\":\"WVWZZZ1JZXW000001\","
                                        + "\"licensePlate\":\"1234ABC\","
                                        + "\"brand\":\"Toyota\","
                                        + "\"model\":\"Corolla\","
                                        + "\"manufacturingYear\":2020,"
                                        + "\"currentMileage\":68500"
                                        + "}"
                        )
        );

        Vehicle vehicle = api.findByPlate("1234ABC");

        assertEquals("1234ABC", vehicle.getLicensePlate());
        assertEquals("Toyota", vehicle.getBrand());
        assertEquals("Corolla", vehicle.getModel());
        assertEquals(68500, vehicle.getCurrentMileage());

        RecordedRequest request =
                server.takeRequest(1, TimeUnit.SECONDS);

        assertNotNull(request);
        assertEquals("GET", request.getMethod());

        assertEquals(
                "/api/public/vehicles/plate/1234ABC",
                request.getPath()
        );
    }

    @Test
    public void vehiculoNoEncontradoDevuelve404()
            throws Exception {

        server.enqueue(
                new MockResponse().setResponseCode(404)
        );

        try {
            api.findByPlate("9999ZZZ");
            fail("Se esperaba un error HTTP 404");

        } catch (VehicleApi.HttpException error) {
            assertEquals(404, error.getStatusCode());
        }
    }

    @Test(expected = JSONException.class)
    public void respuestaIncompletaEsRechazada()
            throws Exception {

        server.enqueue(
                new MockResponse()
                        .setResponseCode(200)
                        .setBody("{\"licensePlate\":\"1234ABC\"}")
        );

        api.findByPlate("1234ABC");
    }
}
