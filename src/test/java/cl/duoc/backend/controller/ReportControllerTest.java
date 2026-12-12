package cl.duoc.backend.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.backend.entity.Appointment;
import cl.duoc.backend.entity.AppointmentStatus;
import cl.duoc.backend.entity.Attention;
import cl.duoc.backend.entity.Pet;
import cl.duoc.backend.entity.User;
import cl.duoc.backend.entity.VeterinaryService;
import cl.duoc.backend.repository.AppointmentMedicineRepository;
import cl.duoc.backend.repository.AppointmentRepository;
import cl.duoc.backend.repository.AppointmentStatusRepository;
import cl.duoc.backend.repository.AttentionRepository;
import cl.duoc.backend.repository.PetRepository;
import cl.duoc.backend.repository.RoleRepository;
import cl.duoc.backend.repository.UserRepository;
import cl.duoc.backend.repository.VaccinationRepository;
import cl.duoc.backend.repository.VeterinaryServiceRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
class ReportControllerTest {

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
    private AppointmentStatusRepository statusRepository;

    @Autowired
    private VeterinaryServiceRepository serviceRepository;

    @Autowired
    private JwtEncoder jwtEncoder;

    @BeforeEach
    void setup() {
        vaccinationRepository.deleteAll();
        appointmentMedicineRepository.deleteAll();
        attentionRepository.deleteAll();
        appointmentRepository.deleteAll();
        petRepository.deleteAll();
        userRepository.deleteAll();

        User owner = new User();
        owner.setUsername("owner@example.com");
        owner.setEmail("owner@example.com");
        owner.setPassword("not-used-by-this-test");
        owner.setActive(true);
        owner.setRole(roleRepository.findByName("CLIENTE").orElseThrow());
        owner = userRepository.save(owner);

        Pet nuevaMascota = new Pet();
        nuevaMascota.setName("Boby");
        nuevaMascota.setSpecies("Perro");
        nuevaMascota.setBreed("Labrador");
        nuevaMascota.setOwner(owner);
        nuevaMascota = petRepository.save(nuevaMascota);

        Pet mascotaAntigua = new Pet();
        mascotaAntigua.setName("Pelusa");
        mascotaAntigua.setSpecies("Gato");
        mascotaAntigua.setBreed("Angora");
        mascotaAntigua.setOwner(owner);
        mascotaAntigua = petRepository.save(mascotaAntigua);

        AppointmentStatus completada = statusRepository.findByName("COMPLETADA").orElseThrow();
        VeterinaryService consulta = serviceRepository.findByName("Consulta").orElseThrow();

        // Primera cita de Boby hoy -> entra como paciente nuevo en el rango de hoy
        Appointment citaBoby = new Appointment();
        citaBoby.setPet(nuevaMascota);
        citaBoby.setUser(owner);
        citaBoby.setService(consulta);
        citaBoby.setScheduledAt(LocalDateTime.now().withHour(10).withMinute(0));
        citaBoby.setStatus(completada);
        citaBoby = appointmentRepository.save(citaBoby);

        // Pelusa tuvo una cita hace 10 días y otra hoy -> su MIN(scheduledAt) fue hace 10 días
        Appointment citaPelusaAntigua = new Appointment();
        citaPelusaAntigua.setPet(mascotaAntigua);
        citaPelusaAntigua.setUser(owner);
        citaPelusaAntigua.setService(consulta);
        citaPelusaAntigua.setScheduledAt(LocalDateTime.now().minusDays(10));
        citaPelusaAntigua.setStatus(completada);
        appointmentRepository.save(citaPelusaAntigua);

        Appointment citaPelusaHoy = new Appointment();
        citaPelusaHoy.setPet(mascotaAntigua);
        citaPelusaHoy.setUser(owner);
        citaPelusaHoy.setService(consulta);
        citaPelusaHoy.setScheduledAt(LocalDateTime.now().withHour(11).withMinute(0));
        citaPelusaHoy.setStatus(completada);
        appointmentRepository.save(citaPelusaHoy);

        Attention attention = new Attention();
        attention.setAppointment(citaBoby);
        attention.setDiagnosis("Control sano");
        attention.setTreatment("Ninguno");
        attentionRepository.save(attention);
    }

    @Test
    void returnsAttentionsByPeriodForVet() throws Exception {
        String today = LocalDate.now().toString();
        mockMvc.perform(get("/api/v1/reports/attentions-by-period")
                        .param("from", today)
                        .param("to", today)
                        .header(HttpHeaders.AUTHORIZATION, bearerToken("vet-id", "VETERINARIO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].petName").value("Boby"))
                .andExpect(jsonPath("$[0].diagnosis").value("Control sano"));
    }

    @Test
    void returns400WhenPeriodRangeIsInvalidOrMissing() throws Exception {
        String today = LocalDate.now().toString();
        String yesterday = LocalDate.now().minusDays(1).toString();

        mockMvc.perform(get("/api/v1/reports/attentions-by-period")
                        .param("from", today)
                        .param("to", yesterday)
                        .header(HttpHeaders.AUTHORIZATION, bearerToken("admin-id", "ADMIN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/v1/reports/attentions-by-period")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken("admin-id", "ADMIN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void returnsAttentionsByStatusForAdmin() throws Exception {
        mockMvc.perform(get("/api/v1/reports/attentions-by-status")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken("admin-id", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("COMPLETADA"))
                .andExpect(jsonPath("$[0].count").value(1));
    }

    @Test
    void returnsOnlyNewPatientsWhoseFirstAppointmentIsInRange() throws Exception {
        String today = LocalDate.now().toString();
        mockMvc.perform(get("/api/v1/reports/new-patients")
                        .param("from", today)
                        .param("to", today)
                        .header(HttpHeaders.AUTHORIZATION, bearerToken("vet-id", "VETERINARIO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Boby"));
    }

    @Test
    void returns403WhenClientAccessesReports() throws Exception {
        String today = LocalDate.now().toString();
        String clientToken = bearerToken("client-id", "CLIENTE");

        mockMvc.perform(get("/api/v1/reports/attentions-by-period")
                        .param("from", today)
                        .param("to", today)
                        .header(HttpHeaders.AUTHORIZATION, clientToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/v1/reports/attentions-by-status")
                        .header(HttpHeaders.AUTHORIZATION, clientToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/v1/reports/new-patients")
                        .param("from", today)
                        .param("to", today)
                        .header(HttpHeaders.AUTHORIZATION, clientToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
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
