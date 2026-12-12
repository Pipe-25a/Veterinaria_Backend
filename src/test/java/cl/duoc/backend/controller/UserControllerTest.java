package cl.duoc.backend.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.backend.entity.Role;
import cl.duoc.backend.entity.User;
import cl.duoc.backend.repository.AppointmentMedicineRepository;
import cl.duoc.backend.repository.AppointmentRepository;
import cl.duoc.backend.repository.AttentionRepository;
import cl.duoc.backend.repository.PetRepository;
import cl.duoc.backend.repository.RoleRepository;
import cl.duoc.backend.repository.UserRepository;
import cl.duoc.backend.repository.VaccinationRepository;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "app.jwt.secret=test-jwt-secret-that-is-at-least-32-bytes")
@ActiveProfiles("dev")
@AutoConfigureMockMvc
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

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
    private JwtEncoder jwtEncoder;

    @BeforeEach
    void cleanUsers() {
        vaccinationRepository.deleteAll();
        appointmentMedicineRepository.deleteAll();
        attentionRepository.deleteAll();
        appointmentRepository.deleteAll();
        petRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void reactivatesInactiveUserAsAdmin() throws Exception {
        User inactive = createUser("inactive@example.com", "CLIENTE", false);

        mockMvc.perform(patch("/api/v1/users/{id}/reactivar", inactive.getIdUser())
                        .header(HttpHeaders.AUTHORIZATION, bearerToken("admin-subject", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.idUser").value(inactive.getIdUser()));
    }

    @Test
    void returns404WhenUserDoesNotExist() throws Exception {
        mockMvc.perform(patch("/api/v1/users/{id}/reactivar", "missing-user")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken("admin-subject", "ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void returns422WhenUserIsAlreadyActive() throws Exception {
        User active = createUser("active@example.com", "CLIENTE", true);

        mockMvc.perform(patch("/api/v1/users/{id}/reactivar", active.getIdUser())
                        .header(HttpHeaders.AUTHORIZATION, bearerToken("admin-subject", "ADMIN")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void returns403WhenCallerIsNotAdmin() throws Exception {
        User inactive = createUser("inactive@example.com", "CLIENTE", false);

        mockMvc.perform(patch("/api/v1/users/{id}/reactivar", inactive.getIdUser())
                        .header(HttpHeaders.AUTHORIZATION, bearerToken("client-subject", "CLIENTE")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void returns403WhenVetAccessesUsers() throws Exception {
        mockMvc.perform(get("/api/v1/users")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken("vet-subject", "VETERINARIO")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    private User createUser(String email, String roleName, boolean active) {
        User user = new User();
        user.setUsername(email);
        user.setEmail(email);
        user.setPassword("not-used-by-this-test");
        user.setActive(active);
        user.setRole(roleRepository.findByName(roleName).orElseThrow());
        return userRepository.save(user);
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
