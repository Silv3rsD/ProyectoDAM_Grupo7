package com.autentifpcar.mobile;

import static org.junit.Assert.*;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class SessionManagerTest {

    private SessionManager session;

    @Before
    public void preparar() {
        session = SessionManager.getInstance();
        session.logout();
    }

    @After
    public void limpiar() {
        session.logout();
    }

    @Test
    public void sinSesionNoEstaAutenticado() {
        assertFalse(session.isLoggedIn());
        assertNull(session.getToken());
        assertNull(session.getRole());
    }

    @Test
    public void guardaSesionIndividual() {
        session.saveSession("token-123", "INDIVIDUAL");

        assertTrue(session.isLoggedIn());
        assertEquals("token-123", session.getToken());
        assertEquals("INDIVIDUAL", session.getRole());
    }

    @Test
    public void guardaSesionAdministrador() {
        session.saveSession("token-admin", "ADMIN");

        assertTrue(session.isLoggedIn());
        assertEquals("ADMIN", session.getRole());
    }

    @Test
    public void cerrarSesionBorraCredenciales() {
        session.saveSession("token-123", "ADMIN");
        session.logout();

        assertFalse(session.isLoggedIn());
        assertNull(session.getToken());
        assertNull(session.getRole());
    }

    @Test
    public void nuevaSesionSustituyeAnterior() {
        session.saveSession("token-1", "INDIVIDUAL");
        session.saveSession("token-2", "ADMIN");

        assertEquals("token-2", session.getToken());
        assertEquals("ADMIN", session.getRole());
    }
}
