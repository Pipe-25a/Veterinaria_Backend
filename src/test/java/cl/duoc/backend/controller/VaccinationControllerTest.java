package cl.duoc.backend.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.backend.entity.Pet;
import cl.duoc.backend.entity.User;
import cl.duoc.backend.entity.Vaccination;
import cl.duoc.backend.repository.AppointmentMedicineRepository;
import cl.duoc.backend.repository.AppointmentRepository;
import cl.duoc.backend.repository.AttentionRepository;
import cl.duoc.backend.repository.PetRepository;
import cl.duoc.backend.repository.RoleRepository;
import cl.duoc.backend.repository.UserRepository;
import cl.duoc.backend.repository.VaccinationRepository;
import java.time.Instant;
import java.time.LocalDate;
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
class VaccinationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private VaccinationRepository vaccinationRepository;

    @Autowired
    private AppointmentMedicineRepository appointmentMedicineRepository;

    @Autowired
    private AttentionRepository attentionRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private PetRepository petRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private JwtEncoder jwtEncoder;

    private User clienteA;
    private User clienteB;

    @BeforeEach
    void setup() {
        vaccinationRepository.deleteAll();
        appointmentMedicineRepository.deleteAll();
        attentionRepository.deleteAll();
        appointmentRepository.deleteAll();
        petRepository.deleteAll();
        userRepository.deleteAll();

        clienteA = createClient("clienteA@example.com");
        clienteB = createClient("clienteB@example.com");

        Pet petA = createPet("Luna", clienteA);
        Pet petB = createPet("Michi", clienteB);

        createVaccination(petA, "Séxtuple", LocalDate.now().plusDays(10));
        createVaccination(petB, "Antirrábica", LocalDate.now().plusDays(20));
        createVaccination(petA, "Lejana", LocalDate.now().plusDays(45));
    }

    @Test
    void returnsAllUpcomingWithinDaysForVet() throws Exception {
        mockMvc.perform(get("/api/v1/vaccinations/upcoming")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken("vet-id", "VETERINARIO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Séxtuple"))
                .andExpect(jsonPath("$[1].name").value("Antirrábica"));
    }

    @Test
    void filtersUpcomingByOwnerForClient() throws Exception {
        mockMvc.perform(get("/api/v1/vaccinations/upcoming")
                        .param("days", "30")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken(clienteA.getIdUser(), "CLIENTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Séxtuple"));
    }

    @Test
    void returns400WhenDaysIsInvalid() throws Exception {
        mockMvc.perform(get("/api/v1/vaccinations/upcoming")
                        .param("days", "0")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken("vet-id", "VETERINARIO")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    private User createClient(String email) {
        User user = new User();
        user.setUsername(email);
        user.setEmail(email);
        user.setPassword("not-used-by-this-test");
        user.setActive(true);
        user.setRole(roleRepository.findByName("CLIENTE").orElseThrow());
        return userRepository.save(user);
    }

    private Pet createPet(String name, User owner) {
        Pet pet = new Pet();
        pet.setName(name);
        pet.setSpecies("Perro");
        pet.setOwner(owner);
        return petRepository.save(pet);
    }

    private Vaccination createVaccination(Pet pet, String name, LocalDate nextDueDate) {
        Vaccination vaccination = new Vaccination();
        vaccination.setPet(pet);
        vaccination.setName(name);
        vaccination.setAppliedAt(LocalDate.now().minusMonths(11));
        vaccination.setNextDueDate(nextDueDate);
        return vaccinationRepository.save(vaccination);
    }

    private String bearerToken(String subject, String role) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(subject)
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .claim("roles", List.of(role))
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return "Bearer " + token;
    }
}
