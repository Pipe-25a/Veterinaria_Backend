package cl.duoc.backend.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.backend.entity.User;
import cl.duoc.backend.support.TestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** B13: POST /api/v1/auth/refresh */
@SpringBootTest(properties = "app.jwt.secret=test-jwt-secret-that-is-at-least-32-bytes")
@ActiveProfiles("dev")
@AutoConfigureMockMvc
class AuthRefreshTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestSupport support;

    @BeforeEach
    void setup() {
        support.cleanDatabase();
    }

    @Test
    void reissuesTokenForActiveUser() throws Exception {
        User user = support.createUser("activo@example.com", "CLIENTE", true);

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(user.getIdUser(), "CLIENTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.userId").value(user.getIdUser()));
    }

    @Test
    void returns401WhenUserIsInactive() throws Exception {
        User user = support.createUser("inactivo@example.com", "CLIENTE", false);

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(user.getIdUser(), "CLIENTE")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void returns401WithInvalidToken() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void returns401WithoutToken() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh"))
                .andExpect(status().isUnauthorized());
    }
}
