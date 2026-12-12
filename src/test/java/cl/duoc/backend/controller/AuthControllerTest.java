package cl.duoc.backend.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
class AuthControllerTest {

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
    void returns401WhenSessionUserIsInactive() throws Exception {
        User inactiveUser = createInactiveUser();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken(inactiveUser.getIdUser(), Instant.now().plusSeconds(300))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void returns401WhenTokenIsInvalid() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void returns401WhenTokenIsExpired() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken("user-id", Instant.now().minusSeconds(1))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void refreshesTokenWhenUserIsActive() throws Exception {
        User activeUser = createUser("active@example.com", "CLIENTE", true);

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken(activeUser.getIdUser(), Instant.now().plusSeconds(300))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.userId").value(activeUser.getIdUser()))
                .andExpect(jsonPath("$.username").value("active@example.com"))
                .andExpect(jsonPath("$.role").value("CLIENTE"));
    }

    @Test
    void refreshReturns401WhenUserIsInactive() throws Exception {
        User inactiveUser = createInactiveUser();

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken(inactiveUser.getIdUser(), Instant.now().plusSeconds(300))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void refreshReturns401WhenTokenIsInvalid() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void refreshReturns401WhenTokenIsExpired() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken("user-id", Instant.now().minusSeconds(1))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    private User createInactiveUser() {
        return createUser("inactive@example.com", "CLIENTE", false);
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

    private String bearerToken(String subject, Instant expiresAt) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(subject)
                .issuedAt(now.minusSeconds(30))
                .expiresAt(expiresAt)
                .claim("roles", List.of("CLIENTE"))
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return "Bearer " + token;
    }
}
