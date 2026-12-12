package cl.duoc.backend.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.backend.entity.Pet;
import cl.duoc.backend.entity.User;
import cl.duoc.backend.entity.Vaccination;
import cl.duoc.backend.repository.VaccinationRepository;
import cl.duoc.backend.support.TestSupport;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** B9: GET /api/v1/vaccinations/upcoming?days= */
@SpringBootTest(properties = "app.jwt.secret=test-jwt-secret-that-is-at-least-32-bytes")
@ActiveProfiles("dev")
@AutoConfigureMockMvc
class VaccinationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestSupport support;

    @Autowired
    private VaccinationRepository vaccinationRepository;

    private User clienteA;

    @BeforeEach
    void setup() {
        support.cleanDatabase();
        clienteA = support.createUser("clienteA@example.com", "CLIENTE", true);
        User clienteB = support.createUser("clienteB@example.com", "CLIENTE", true);
        Pet petA = support.createPet("Luna", clienteA);
        Pet petB = support.createPet("Michi", clienteB);

        createVaccination(petA, "Séxtuple", LocalDate.now().plusDays(10));
        createVaccination(petB, "Antirrábica", LocalDate.now().plusDays(20));
        createVaccination(petA, "Lejana", LocalDate.now().plusDays(45));
    }

    @Test
    void vetSeesAllUpcomingWithinDefaultThirtyDays() throws Exception {
        mockMvc.perform(get("/api/v1/vaccinations/upcoming")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("vet-id", "VETERINARIO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Séxtuple"))
                .andExpect(jsonPath("$[1].name").value("Antirrábica"));
    }

    @Test
    void daysParameterWidensTheWindow() throws Exception {
        mockMvc.perform(get("/api/v1/vaccinations/upcoming")
                        .param("days", "60")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("vet-id", "VETERINARIO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void ownerOnlySeesVaccinesOfOwnPets() throws Exception {
        mockMvc.perform(get("/api/v1/vaccinations/upcoming")
                        .param("days", "30")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(clienteA.getIdUser(), "CLIENTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Séxtuple"));
    }

    @Test
    void receptionistCanConsultUpcoming() throws Exception {
        mockMvc.perform(get("/api/v1/vaccinations/upcoming")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("recep-id", "RECEPCIONISTA")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void returns400WhenDaysIsInvalid() throws Exception {
        mockMvc.perform(get("/api/v1/vaccinations/upcoming")
                        .param("days", "0")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("vet-id", "VETERINARIO")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returns401WithoutToken() throws Exception {
        mockMvc.perform(get("/api/v1/vaccinations/upcoming"))
                .andExpect(status().isUnauthorized());
    }

    private void createVaccination(Pet pet, String name, LocalDate expiresAt) {
        Vaccination vaccination = new Vaccination();
        vaccination.setPet(pet);
        vaccination.setName(name);
        vaccination.setAppliedAt(LocalDate.now().minusMonths(11));
        vaccination.setExpiresAt(expiresAt);
        vaccinationRepository.save(vaccination);
    }
}
