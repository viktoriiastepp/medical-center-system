package com.medicalcenter.integration;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Bonus integration tests: the full app with security, sample data and the error handler. */
@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTest {

    private static final String PASSWORD = "demo123";

    @Autowired
    MockMvc mvc;

    @Test
    void requestWithoutLogin_returns401WithJsonBody() throws Exception {
        mvc.perform(get("/api/patients"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/patients"));
    }

    @Test
    void unknownPatient_returns404WithStandardErrorBody() throws Exception {
        mvc.perform(get("/api/patients/PAT-9999").with(httpBasic("reception", PASSWORD)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("No patient found with ID PAT-9999"))
                .andExpect(jsonPath("$.path").value("/api/patients/PAT-9999"));
    }

    @Test
    void invalidPatient_returns400NamingTheWrongFields() throws Exception {
        String body = "{\"firstName\":\"\",\"lastName\":\"Lopez\",\"dateOfBirth\":\"2099-01-01\",\"phone\":\"abc\",\"email\":\"not-an-email\"}";
        mvc.perform(post("/api/patients").with(httpBasic("reception", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.firstName").exists())
                .andExpect(jsonPath("$.fieldErrors.dateOfBirth").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    void podiatristEditingDentalCase_returns403() throws Exception {
        String body = "{\"visitDate\":\"2026-11-20\",\"diagnosis\":\"x\",\"treatmentType\":\"x\",\"affectedTeeth\":\"16\"}";
        mvc.perform(put("/api/cases/DEN-001/dental-record").with(httpBasic("dr.wilson", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void receptionistViewingCase_doesNotSeeClinicalRecord() throws Exception {
        mvc.perform(get("/api/cases/DEN-001").with(httpBasic("reception", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clinicalRecordHidden").value(true))
                .andExpect(jsonPath("$.clinicalRecord").doesNotExist());
    }

    @Test
    void financialSummary_matchesAppendixE() throws Exception {
        mvc.perform(get("/api/finance/patients/PAT-0001/summary").with(httpBasic("finance", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.remainingBudget").value(200.0))
                .andExpect(jsonPath("$.outstandingBalance").value(50.0));
    }

    @Test
    void specialistPayments_total180ForTheSampleCases() throws Exception {
        mvc.perform(post("/api/specialist-payments/calculate").with(httpBasic("finance", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPayment").value(180.0));
    }

    @Test
    void unsupportedHttpMethod_returns405WithJsonBody() throws Exception {
        mvc.perform(patch("/api/patients/PAT-0001").with(httpBasic("reception", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.path").value("/api/patients/PAT-0001"));
    }

    @Test
    void adminCanListUsers() throws Exception {
        mvc.perform(get("/api/users").with(httpBasic("admin", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").exists());
    }

    @Test
    void receptionCannotListUsers() throws Exception {
        mvc.perform(get("/api/users").with(httpBasic("reception", PASSWORD)))
                .andExpect(status().isForbidden());
    }
}
