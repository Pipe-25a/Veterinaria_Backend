package cl.duoc.backend.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.backend.entity.Attention;
import cl.duoc.backend.entity.Pet;
import cl.duoc.backend.entity.User;
import cl.duoc.backend.repository.AttentionRepository;
import cl.duoc.backend.support.TestSupport;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** B10: reportes de atenciones por período, por estado y pacientes nuevos. */
@SpringBootTest(properties = "app.jwt.secret=test-jwt-secret-that-is-at-least-32-bytes")
@ActiveProfiles("dev")
@AutoConfigureMockMvc
class ReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestSupport support;

    @Autowired
    private AttentionRepository attentionRepository;

    private final String today = LocalDate.now().toString();

    @BeforeEach
    void setup() {
        support.cleanDatabase();
        User owner = support.createUser("owner@example.com", "CLIENTE", true);

        Pet nueva = support.createPet("Boby", owner);
        Pet antigua = support.createPet("Pelusa", owner);

        // Boby: su primera cita es hoy -> paciente nuevo hoy
        var citaBoby = support.createAppointment(nueva, owner,
                LocalDateTime.now().withHour(10).withMinute(0), "COMPLETADA");
        // Pelusa: primera cita hace 10 días, otra hoy -> NO es nueva hoy
        support.createAppointment(antigua, owner, LocalDateTime.now().minusDays(10), "COMPLETADA");
        support.createAppointment(antigua, owner, LocalDateTime.now().withHour(11).withMinute(0), "COMPLETADA");

        Attention attention = new Attention();
        attention.setAppointment(citaBoby);
        attention.setPet(nueva);
        attention.setDiagnosis("Control general");
        attentionRepository.save(attention);
    }

    @Test
    void attentionsByPeriodReturnsTodaysAttention() throws Exception {
        mockMvc.perform(get("/api/v1/reports/attentions-by-period")
                        .param("from", today)
                        .param("to", today)
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("vet-id", "VETERINARIO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", Matchers.hasSize(1)))
                .andExpect(jsonPath("$[0].petName").value("Boby"))
                .andExpect(jsonPath("$[0].diagnosis").value("Control general"));
    }

    @Test
    void attentionsByPeriodIsEmptyOutsideTheRange() throws Exception {
        String from = LocalDate.now().minusDays(30).toString();
        String to = LocalDate.now().minusDays(20).toString();

        mockMvc.perform(get("/api/v1/reports/attentions-by-period")
                        .param("from", from)
                        .param("to", to)
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("vet-id", "VETERINARIO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", Matchers.hasSize(0)));
    }

    @Test
    void attentionsByPeriodFiltersByStatus() throws Exception {
        mockMvc.perform(get("/api/v1/reports/attentions-by-period")
                        .param("from", today)
                        .param("to", today)
                        .param("status", "COMPLETADA")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("vet-id", "VETERINARIO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", Matchers.hasSize(1)));

        mockMvc.perform(get("/api/v1/reports/attentions-by-period")
                        .param("from", today)
                        .param("to", today)
                        .param("status", "PENDIENTE")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("vet-id", "VETERINARIO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", Matchers.hasSize(0)));
    }

    @Test
    void attentionsByStatusGroupsByAppointmentStatus() throws Exception {
        mockMvc.perform(get("/api/v1/reports/attentions-by-status")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("admin-id", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", Matchers.hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("COMPLETADA"))
                .andExpect(jsonPath("$[0].count").value(1));
    }

    @Test
    void newPatientsOnlyIncludesPetsWhoseFirstAppointmentIsInRange() throws Exception {
        mockMvc.perform(get("/api/v1/reports/new-patients")
                        .param("from", today)
                        .param("to", today)
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("recep-id", "RECEPCIONISTA")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", Matchers.hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Boby"));
    }

    @Test
    void returns400WhenFromIsAfterTo() throws Exception {
        mockMvc.perform(get("/api/v1/reports/attentions-by-period")
                        .param("from", LocalDate.now().toString())
                        .param("to", LocalDate.now().minusDays(1).toString())
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("vet-id", "VETERINARIO")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returns403WhenOwnerAsksForReports() throws Exception {
        mockMvc.perform(get("/api/v1/reports/attentions-by-status")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("cliente-id", "CLIENTE")))
                .andExpect(status().isForbidden());
    }
}
