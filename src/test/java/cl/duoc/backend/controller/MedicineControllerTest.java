package cl.duoc.backend.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.backend.entity.Medicine;
import cl.duoc.backend.repository.AppointmentMedicineRepository;
import cl.duoc.backend.repository.MedicineRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "app.jwt.secret=test-jwt-secret-that-is-at-least-32-bytes")
@ActiveProfiles("dev")
@AutoConfigureMockMvc
class MedicineControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MedicineRepository medicineRepository;

    @Autowired
    private AppointmentMedicineRepository appointmentMedicineRepository;

    @Autowired
    private JwtEncoder jwtEncoder;

    @BeforeEach
    void setup() {
        appointmentMedicineRepository.deleteAll();
        medicineRepository.deleteAll();

        saveMedicine("Amoxicilina", 2, true);
        saveMedicine("Meloxicam", 5, true);
        saveMedicine("Inactiva Critica", 1, false);
        saveMedicine("Ibuprofeno Vet", 12, true);
    }

    @Test
    void returnsActiveCriticalMedicinesWithDefaultThreshold() throws Exception {
        mockMvc.perform(get("/api/v1/medicines/critical")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Amoxicilina"))
                .andExpect(jsonPath("$[1].name").value("Meloxicam"));
    }

    @Test
    void returnsActiveCriticalMedicinesWithCustomThreshold() throws Exception {
        mockMvc.perform(get("/api/v1/medicines/critical")
                        .param("threshold", "2")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Amoxicilina"));
    }

    @Test
    void returns400WhenThresholdIsNegative() throws Exception {
        mockMvc.perform(get("/api/v1/medicines/critical")
                        .param("threshold", "-1")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    private void saveMedicine(String name, int stock, boolean active) {
        Medicine med = new Medicine();
        med.setName(name);
        med.setPrice(BigDecimal.valueOf(5000));
        med.setStock(stock);
        med.setActive(active);
        medicineRepository.save(med);
    }

    private String bearerToken() {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("vet-id")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .claim("roles", List.of("VETERINARIO"))
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return "Bearer " + token;
    }
}
