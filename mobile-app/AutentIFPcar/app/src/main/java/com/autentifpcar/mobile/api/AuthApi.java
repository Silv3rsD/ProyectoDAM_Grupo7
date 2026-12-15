package com.autentifpcar.mobile.api;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class AuthApi {

    private final String baseUrl;

    public AuthApi(String baseUrl) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    public LoginResult login(String username, String password)
            throws IOException, JSONException {

        HttpURLConnection connection = null;

        try {
            URL url = new URL(baseUrl + "/api/auth/login");

            connection = (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("POST");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            connection.setDoOutput(true);

            connection.setRequestProperty(
                    "Content-Type",
                    "application/json; charset=UTF-8"
            );

            connection.setRequestProperty(
                    "Accept",
                    "application/json"
            );

            // Preparamos el JSON que espera Spring Boot.
            JSONObject request = new JSONObject();
            request.put("username", username);
            request.put("password", password);

            byte[] data = request.toString().getBytes(
                    StandardCharsets.UTF_8
            );

            // Enviamos las credenciales.
            try (OutputStream output = connection.getOutputStream()) {
                output.write(data);
            }

            // Comprobamos la respuesta HTTP.
            int code = connection.getResponseCode();

            if (code != HttpURLConnection.HTTP_OK) {
                throw new HttpException(code);
            }

            // Leemos la respuesta del servidor.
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

            JSONObject response = new JSONObject(body.toString());

            String token = response.optString("token", "");
            String role = response.optString("role", "");

            if (token.isEmpty() || role.isEmpty()) {
                throw new JSONException("Respuesta de login incompleta");
            }

            return new LoginResult(token, role);

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    public String getCurrentUsername(String token)
            throws IOException, JSONException {

        if (token == null || token.isEmpty()) {
            throw new IOException("No hay una sesión activa");
        }

        HttpURLConnection connection = null;

        try {
            URL url = new URL(baseUrl + "/api/auth/me");

            connection = (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("GET");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);

            connection.setRequestProperty(
                    "Accept",
                    "application/json"
            );

            // Enviamos el JWT para identificarnos.
            connection.setRequestProperty(
                    "Authorization",
                    "Bearer " + token
            );

            int code = connection.getResponseCode();

            if (code != HttpURLConnection.HTTP_OK) {
                throw new HttpException(code);
            }

            // Leemos el JSON recibido.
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

            JSONObject response = new JSONObject(body.toString());

            String username = response.optString("username", "");

            if (username.isEmpty()) {
                throw new JSONException(
                        "La respuesta no contiene el nombre de usuario"
                );
            }

            return username;

        } finally {

            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    // Resultado de un inicio de sesión correcto.
    public static class LoginResult {

        private final String token;
        private final String role;

        public LoginResult(String token, String role) {
            this.token = token;
            this.role = role;
        }

        public String getToken() {
            return token;
        }

        public String getRole() {
            return role;
        }
    }

    // Permite conocer el código de un error HTTP.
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
