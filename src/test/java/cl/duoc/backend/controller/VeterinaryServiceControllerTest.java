package cl.duoc.backend.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.backend.entity.VeterinaryService;
import cl.duoc.backend.repository.VeterinaryServiceRepository;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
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
class VeterinaryServiceControllerTest {

    private static final List<String> TEST_SERVICE_NAMES = List.of(
            "Test Cirugía Mayor",
            "Test Consulta General",
            "Test Servicio Legacy");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private VeterinaryServiceRepository serviceRepository;

    @Autowired
    private JwtEncoder jwtEncoder;

    @BeforeEach
    void setup() {
        cleanTestServices();
        saveService("Test Cirugía Mayor", false);
        saveService("Test Consulta General", true);
        saveService("Test Servicio Legacy", null);
    }

    @AfterEach
    void cleanup() {
        cleanTestServices();
    }

    @Test
    void returnsOnlyUnavailableServices() throws Exception {
        mockMvc.perform(get("/api/v1/services/unavailable")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Test Cirugía Mayor"))
                .andExpect(jsonPath("$[0].available").value(false));
    }

    private void cleanTestServices() {
        for (String name : TEST_SERVICE_NAMES) {
            serviceRepository.findByName(name).ifPresent(serviceRepository::delete);
        }
    }

    private void saveService(String name, Boolean available) {
        VeterinaryService service = new VeterinaryService();
        service.setName(name);
        service.setAvailable(available);
        serviceRepository.save(service);
    }

    private String bearerToken() {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("user-id")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .claim("roles", List.of("CLIENTE"))
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return "Bearer " + token;
    }
}
