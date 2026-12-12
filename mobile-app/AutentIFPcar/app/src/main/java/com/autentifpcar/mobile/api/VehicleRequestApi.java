package com.autentifpcar.mobile.api;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class VehicleRequestApi {

    private static final long MAX_BYTES = 5L * 1024 * 1024;

    private final String baseUrl;
    private final ContentResolver resolver;

    public VehicleRequestApi(
            String baseUrl,
            ContentResolver resolver
    ) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.resolver = resolver;
    }

    // Comprobamos los documentos antes de crear el vehículo.
    public void validateDocuments(List<Uri> documents)
            throws IOException {

        if (documents.size() > 3) {
            throw new IOException(
                    "Solo se permiten 3 documentos."
            );
        }

        for (Uri uri : documents) {

            String name = getFilename(uri);
            getMimeType(name);

            long total = 0;
            byte[] buffer = new byte[8192];

            try (InputStream input = openFile(uri)) {

                int count;

                while ((count = input.read(buffer)) != -1) {

                    total += count;

                    if (total > MAX_BYTES) {
                        throw new IOException(
                                "El archivo supera 5 MB: " + name
                        );
                    }
                }
            }

            if (total == 0) {
                throw new IOException(
                        "El archivo está vacío: " + name
                );
            }
        }
    }

    // Paso 1: creación de un vehículo.
    public CreateResult createVehicle(
            String token,
            String plate,
            String vin,
            String brand,
            String model,
            int year,
            int mileage
    ) throws IOException, JSONException {

        HttpURLConnection connection = null;

        try {

            URL url = new URL(baseUrl + "/api/vehicles");

            connection = (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("POST");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(30000);
            connection.setDoOutput(true);

            connection.setRequestProperty(
                    "Authorization",
                    "Bearer " + token
            );

            connection.setRequestProperty(
                    "Content-Type",
                    "application/json; charset=UTF-8"
            );

            JSONObject json = new JSONObject();

            json.put("vin", vin);
            json.put("licensePlate", plate);
            json.put("brand", brand);
            json.put("model", model);
            json.put("manufacturingYear", year);
            json.put("currentMileage", mileage);

            byte[] data = json.toString().getBytes(
                    StandardCharsets.UTF_8
            );

            try (OutputStream output =
                         connection.getOutputStream()) {

                output.write(data);
            }

            int code = connection.getResponseCode();

            if (code != 201) {
                throw new HttpException(code);
            }

            StringBuilder body = new StringBuilder();

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(
                            connection.getInputStream(),
                            StandardCharsets.UTF_8
                    )
            )) {

                String line;

                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
            }

            JSONObject response = new JSONObject(
                    body.toString()
            );

            String returnedVin = response.getString("vin");
            String status = response.getString("reviewStatus");

            if (!vin.equalsIgnoreCase(returnedVin)) {
                throw new JSONException(
                        "El VIN recibido no coincide."
                );
            }

            return new CreateResult(returnedVin, status);

        } finally {

            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    // Paso 2: subir un documento del vehículo.
    public void uploadDocument(
            String token,
            String vin,
            Uri uri
    ) throws IOException {

        String filename = getFilename(uri);
        String mimeType = getMimeType(filename);

        String boundary = "AutentIFPcar-" + UUID.randomUUID();

        HttpURLConnection connection = null;

        try {

            URL url = new URL(baseUrl + "/api/documents");

            connection = (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("POST");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(30000);
            connection.setDoOutput(true);

            connection.setRequestProperty(
                    "Authorization",
                    "Bearer " + token
            );

            connection.setRequestProperty(
                    "Content-Type",
                    "multipart/form-data; boundary=" + boundary
            );

            connection.setChunkedStreamingMode(8192);

            try (OutputStream output =
                         connection.getOutputStream()) {

                write(output,
                        "--" + boundary + "\r\n");

                write(output,
                        "Content-Disposition: form-data; "
                                + "name=\"vehicleVin\"\r\n\r\n");

                write(output, vin + "\r\n");

                write(output,
                        "--" + boundary + "\r\n");

                write(output,
                        "Content-Disposition: form-data; "
                                + "name=\"file\"; filename=\""
                                + filename + "\"\r\n");

                write(output,
                        "Content-Type: "
                                + mimeType + "\r\n\r\n");

                try (InputStream input = openFile(uri)) {

                    byte[] buffer = new byte[8192];
                    int count;
                    long total = 0;

                    while ((count = input.read(buffer)) != -1) {

                        total += count;

                        if (total > MAX_BYTES) {
                            throw new IOException(
                                    "El archivo supera 5 MB."
                            );
                        }

                        output.write(buffer, 0, count);
                    }
                }

                write(output,
                        "\r\n--" + boundary + "--\r\n");
            }

            int code = connection.getResponseCode();

            if (code != 201) {
                throw new HttpException(code);
            }

        } finally {

            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private InputStream openFile(Uri uri)
            throws IOException {

        try {

            InputStream input = resolver.openInputStream(uri);

            if (input == null) {
                throw new IOException(
                        "No se puede leer el documento."
                );
            }

            return input;

        } catch (SecurityException error) {

            throw new IOException(
                    "No hay permiso para leer el archivo.",
                    error
            );
        }
    }

    private String getFilename(Uri uri)
            throws IOException {

        String filename = null;

        try (Cursor cursor = resolver.query(
                uri,
                new String[]{OpenableColumns.DISPLAY_NAME},
                null,
                null,
                null
        )) {

            if (cursor != null && cursor.moveToFirst()) {

                int index = cursor.getColumnIndex(
                        OpenableColumns.DISPLAY_NAME
                );

                if (index >= 0) {
                    filename = cursor.getString(index);
                }
            }

        } catch (SecurityException error) {

            throw new IOException(
                    "No se puede leer el nombre del archivo.",
                    error
            );
        }

        if (filename == null || filename.isEmpty()) {
            throw new IOException(
                    "Documento sin nombre válido."
            );
        }

        // Evitamos caracteres peligrosos en la cabecera HTTP.
        filename = filename.replaceAll(
                "[^A-Za-z0-9._-]",
                "_"
        );

        if (filename.length() > 120) {
            throw new IOException(
                    "Nombre de archivo demasiado largo."
            );
        }

        return filename;
    }

    private static String getMimeType(String filename)
            throws IOException {

        String name = filename.toLowerCase(Locale.ROOT);

        if (name.endsWith(".pdf")) {
            return "application/pdf";
        }

        if (name.endsWith(".jpg")
                || name.endsWith(".jpeg")) {
            return "image/jpeg";
        }

        if (name.endsWith(".png")) {
            return "image/png";
        }

        throw new IOException(
                "Formato de documento no permitido."
        );
    }

    private static void write(
            OutputStream output,
            String value
    ) throws IOException {

        output.write(
                value.getBytes(StandardCharsets.UTF_8)
        );
    }

    public static class CreateResult {

        private final String vin;
        private final String reviewStatus;

        public CreateResult(String vin, String reviewStatus) {
            this.vin = vin;
            this.reviewStatus = reviewStatus;
        }

        public String getVin() {
            return vin;
        }

        public String getReviewStatus() {
            return reviewStatus;
        }
    }

    public static class HttpException extends IOException {

        private final int statusCode;

        public HttpException(int statusCode) {
            super("Error HTTP: " + statusCode);
            this.statusCode = statusCode;
        }

        public int getStatusCode() {
            return statusCode;
        }
    }
}
