package com.autentifpcar.mobile.api;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class AdminApi {

    private final String baseUrl;

    private final OkHttpClient client =
            new OkHttpClient.Builder()
                    .callTimeout(30, TimeUnit.SECONDS)
                    .build();

    public AdminApi(String baseUrl) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    // Listados de solicitudes pendientes.
    public JSONArray getTechnicians(String token)
            throws IOException, JSONException {

        return new JSONArray(get(
                "/api/admin/technicians?status=PENDING",
                token
        ));
    }

    public JSONArray getVehicles(String token)
            throws IOException, JSONException {

        return new JSONArray(get(
                "/api/admin/vehicles?status=PENDING",
                token
        ));
    }

    public JSONArray getRecords(String token)
            throws IOException, JSONException {

        return new JSONArray(get(
                "/api/admin/records?status=PENDING",
                token
        ));
    }

    // Detalle de cualquier solicitud administrativa.
    public JSONObject getDetail(
            String path,
            String token
    ) throws IOException, JSONException {

        return new JSONObject(get(path, token));
    }

    // Aprobar o rechazar una solicitud.
    public void review(
            String path,
            String token,
            String decision,
            String note
    ) throws IOException, JSONException {

        JSONObject json = new JSONObject();

        json.put("decision", decision);
        json.put(
                "note",
                note == null ? JSONObject.NULL : note
        );

        RequestBody body = RequestBody.create(
                MediaType.parse("application/json; charset=utf-8"),
                json.toString()
        );

        Request request = new Request.Builder()
                .url(baseUrl + path + "/decision")
                .header("Authorization", "Bearer " + token)
                .patch(body)
                .build();

        try (Response response =
                     client.newCall(request).execute()) {

            checkResponse(response);
        }
    }

    // Descargar un documento privado.
    public byte[] downloadDocument(
            long id,
            String token
    ) throws IOException {

        Request request = new Request.Builder()
                .url(baseUrl + "/api/documents/" + id + "/download")
                .header("Authorization", "Bearer " + token)
                .get()
                .build();

        try (Response response =
                     client.newCall(request).execute()) {

            checkResponse(response);

            ResponseBody body = response.body();

            if (body == null) {
                throw new IOException("Documento vacío.");
            }

            return body.bytes();
        }
    }

    private String get(
            String path,
            String token
    ) throws IOException {

        Request request = new Request.Builder()
                .url(baseUrl + path)
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/json")
                .get()
                .build();

        try (Response response =
                     client.newCall(request).execute()) {

            checkResponse(response);

            ResponseBody body = response.body();

            if (body == null) {
                throw new IOException("Respuesta vacía.");
            }

            return body.string();
        }
    }

    private void checkResponse(Response response)
            throws IOException {

        if (!response.isSuccessful()) {
            throw new IOException(
                    "Error HTTP " + response.code()
            );
        }
    }
}
