package cl.duoc.backend.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.backend.entity.Medicine;
import cl.duoc.backend.repository.MedicineRepository;
import cl.duoc.backend.support.TestSupport;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** B11: GET /api/v1/medicines/critical?threshold= */
@SpringBootTest(properties = "app.jwt.secret=test-jwt-secret-that-is-at-least-32-bytes")
@ActiveProfiles("dev")
@AutoConfigureMockMvc
class MedicineControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestSupport support;

    @Autowired
    private MedicineRepository medicineRepository;

    @BeforeEach
    void setup() {
        support.cleanDatabase();
        medicineRepository.deleteAll();
        save("Amoxicilina", 2, true);
        save("Ivermectina", 5, true);
        save("Meloxicam", 50, true);
        save("Descontinuado", 0, false);
    }

    @Test
    void returnsActiveMedicinesWithStockAtOrBelowDefaultThreshold() throws Exception {
        mockMvc.perform(get("/api/v1/medicines/critical")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("vet-id", "VETERINARIO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Amoxicilina"))
                .andExpect(jsonPath("$[1].name").value("Ivermectina"));
    }

    @Test
    void thresholdParameterChangesTheResult() throws Exception {
        mockMvc.perform(get("/api/v1/medicines/critical")
                        .param("threshold", "100")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("admin-id", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void returns400WhenThresholdIsNegative() throws Exception {
        mockMvc.perform(get("/api/v1/medicines/critical")
                        .param("threshold", "-1")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("vet-id", "VETERINARIO")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returns403WhenOwnerAsksForCriticalMedicines() throws Exception {
        mockMvc.perform(get("/api/v1/medicines/critical")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("cliente-id", "CLIENTE")))
                .andExpect(status().isForbidden());
    }

    private void save(String name, int stock, boolean active) {
        Medicine medicine = new Medicine();
        medicine.setName(name);
        medicine.setPrice(BigDecimal.valueOf(1000));
        medicine.setStock(stock);
        medicine.setActive(active);
        medicineRepository.save(medicine);
    }
}
