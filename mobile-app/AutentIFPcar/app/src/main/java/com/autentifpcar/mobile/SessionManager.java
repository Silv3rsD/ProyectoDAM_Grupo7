package com.autentifpcar.mobile;

public final class SessionManager {

    // Única instancia que utilizará toda la aplicación.
    private static final SessionManager INSTANCE = new SessionManager();

    private String token;
    private String role;

    // Evitamos crear instancias desde otras clases.
    private SessionManager() {
    }

    public static SessionManager getInstance() {
        return INSTANCE;
    }

    // Guardamos la sesión después de un login correcto.
    public synchronized void saveSession(String token, String role) {
        this.token = token;
        this.role = role;
    }

    public synchronized boolean isLoggedIn() {
        return token != null && !token.isEmpty();
    }

    public synchronized String getToken() {
        return token;
    }

    public synchronized String getRole() {
        return role;
    }

    // Eliminamos los datos de sesión de la memoria.
    public synchronized void logout() {
        token = null;
        role = null;
    }
}
