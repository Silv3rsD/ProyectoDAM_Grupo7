package com.example.demo;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.example.demo.model.AccountStatus;
import com.example.demo.model.Role;

/** Iteración 7: consulta pública del historial por matrícula. */
public class PublicHistoryTests extends RecordTestBase {

    private String userToken;
    private String adminToken;

    @BeforeEach
    public void prepararUsuarios() throws Exception {
        createUser("junit_user", Role.INDIVIDUAL, AccountStatus.ACTIVE, PASS);
        createUser("junit_admin", Role.ADMIN, AccountStatus.ACTIVE, PASS);
        userToken = loginToken("junit_user", PASS);
        adminToken = loginToken("junit_admin", PASS);
        insertVehicle(1, "APPROVED");
    }

    private String history(String plate) throws Exception {
        return mvc.perform(get("/api/public/vehicles/plate/" + plate + "/history")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    public void historial_sinToken_devuelve200() throws Exception {
        history(plate(1));
    }

    @Test
    public void historial_soloMuestraRegistrosAprobados() throws Exception {
        postRecord(adminToken, vin(1), "itv", itvJson()).andExpect(status().isCreated());
        postRecord(userToken, vin(1), "fines", fineJson()).andExpect(status().isCreated());
        postRecord(userToken, vin(1), "repairs", repairJson()).andExpect(status().isCreated());
        Integer repairId = lastId("repairs", "repair_id", vin(1));
        mvc.perform(patch("/api/admin/records/repair/" + repairId + "/decision")
                .header("Authorization", bearer(adminToken)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"decision\":\"REJECTED\",\"note\":\"Dato erroneo\"}")).andExpect(status().isOk());

        String body = history(plate(1));

        assertTrue(body.contains("FAVORABLE"));
        assertFalse(body.contains("Exceso de velocidad"));
        assertFalse(body.contains("Cambio de frenos"));
    }

    @Test
    public void registroPendienteAprobado_apareceDespuesDeAprobarlo() throws Exception {
        postRecord(userToken, vin(1), "records", otherJson()).andExpect(status().isCreated());
        assertFalse(history(plate(1)).contains("Cambio de propietario"));
        Integer id = lastId("others", "other_record_id", vin(1));

        mvc.perform(patch("/api/admin/records/other/" + id + "/decision")
                .header("Authorization", bearer(adminToken)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"decision\":\"APPROVED\"}")).andExpect(status().isOk());

        assertTrue(history(plate(1)).contains("Cambio de propietario"));
    }

    @Test
    public void historial_noExponeDatosPrivados() throws Exception {
        postRecord(userToken, vin(1), "itv", itvJson()).andExpect(status().isCreated());
        Integer id = lastId("itv", "inspection_id", vin(1));
        uploadRecordDocument(userToken, "itvId", id, filePdf("acta.pdf")).andExpect(status().isCreated());
        mvc.perform(patch("/api/admin/records/itv/" + id + "/decision").header("Authorization", bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"APPROVED\"}"))
                .andExpect(status().isOk());

        String body = history(plate(1));

        assertTrue(body.contains("FAVORABLE"));
        for (String forbidden : new String[] { vin(1), "junit_", "submittedBy", "reviewStatus", "reviewNote",
                "reviewedBy", "documents", "acta.pdf", "storageKey" }) {
            assertFalse(body.contains(forbidden), "No debe aparecer: " + forbidden);
        }
    }

    @Test
    public void vehiculoPendiente_devuelve404() throws Exception {
        insertVehicle(2, "PENDING");
        postRecord(adminToken, vin(2), "itv", itvJson()).andExpect(status().isCreated());

        mvc.perform(get("/api/public/vehicles/plate/" + plate(2) + "/history")).andExpect(status().isNotFound());
    }

    @Test
    public void matriculaInexistente404_matriculaInvalida400() throws Exception {
        mvc.perform(get("/api/public/vehicles/plate/ZZT9999/history")).andExpect(status().isNotFound());
        mvc.perform(get("/api/public/vehicles/plate/ab/history")).andExpect(status().isBadRequest());
    }

    @Test
    public void matriculaEnMinusculas_seNormaliza() throws Exception {
        mvc.perform(get("/api/public/vehicles/plate/" + plate(1).toLowerCase() + "/history"))
                .andExpect(status().isOk());
    }

    @Test
    public void vehiculoSinRegistros_devuelveListasVacias() throws Exception {
        String body = history(plate(1));

        assertTrue(body.contains("\"itv\":[]") && body.contains("\"fines\":[]")
                && body.contains("\"repairs\":[]") && body.contains("\"others\":[]"));
    }
}