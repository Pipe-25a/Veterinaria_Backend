package cl.duoc.backend.controller;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.backend.entity.VeterinaryService;
import cl.duoc.backend.repository.VeterinaryServiceRepository;
import cl.duoc.backend.support.TestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** B11: GET /api/v1/services/unavailable */
@SpringBootTest(properties = "app.jwt.secret=test-jwt-secret-that-is-at-least-32-bytes")
@ActiveProfiles("dev")
@AutoConfigureMockMvc
class VeterinaryServiceControllerTest {

    private static final String NAME = "Servicio sin cupo (test)";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestSupport support;

    @Autowired
    private VeterinaryServiceRepository serviceRepository;

    private VeterinaryService unavailable;

    @BeforeEach
    void setup() {
        unavailable = new VeterinaryService();
        unavailable.setName(NAME);
        unavailable.setPrice(java.math.BigDecimal.ZERO);
        unavailable.setAvailable(false);
        unavailable = serviceRepository.save(unavailable);
    }

    @AfterEach
    void cleanup() {
        serviceRepository.delete(unavailable);
    }

    @Test
    void listsOnlyUnavailableServices() throws Exception {
        mockMvc.perform(get("/api/v1/services/unavailable")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("recep-id", "RECEPCIONISTA")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItem(NAME)))
                .andExpect(jsonPath("$[*].name", not(hasItem("Consulta"))));
    }

    @Test
    void returns403WhenOwnerAsksForUnavailableServices() throws Exception {
        mockMvc.perform(get("/api/v1/services/unavailable")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("cliente-id", "CLIENTE")))
                .andExpect(status().isForbidden());
    }
}
