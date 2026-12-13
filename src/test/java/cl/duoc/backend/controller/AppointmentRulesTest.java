package cl.duoc.backend.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.backend.entity.Appointment;
import cl.duoc.backend.entity.Pet;
import cl.duoc.backend.entity.User;
import cl.duoc.backend.repository.VeterinaryServiceRepository;
import cl.duoc.backend.support.TestSupport;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** Reglas de citas: 409 por horario ocupado, 403 entre dueños, confirmar y reagendar. */
@SpringBootTest(properties = "app.jwt.secret=test-jwt-secret-that-is-at-least-32-bytes")
@ActiveProfiles("dev")
@AutoConfigureMockMvc
class AppointmentRulesTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestSupport support;

    @Autowired
    private VeterinaryServiceRepository serviceRepository;

    private User clienteA;
    private User clienteB;
    private Pet petA;
    private Pet petB;
    private LocalDateTime slot1;
    private LocalDateTime slot2;

    @BeforeEach
    void setup() {
        support.cleanDatabase();
        clienteA = support.createUser("clienteA@example.com", "CLIENTE", true);
        clienteB = support.createUser("clienteB@example.com", "CLIENTE", true);
        petA = support.createPet("Luna", clienteA);
        petB = support.createPet("Michi", clienteB);
        slot1 = support.nextOpenDay().atTime(10, 0);
        slot2 = support.nextOpenDay().atTime(11, 0);
    }

    @Test
    void createsAppointmentAsPendingWithReceiptCode() throws Exception {
        mockMvc.perform(post("/api/v1/appointments")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(clienteA.getIdUser(), "CLIENTE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(petA, slot1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusName").value("PENDIENTE"))
                .andExpect(jsonPath("$.receiptCode").isNotEmpty());
    }

    @Test
    void returns409WhenSlotIsAlreadyTaken() throws Exception {
        support.createAppointment(petA, clienteA, slot1, "PENDIENTE");

        mockMvc.perform(post("/api/v1/appointments")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(clienteB.getIdUser(), "CLIENTE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(petB, slot1)))
                .andExpect(status().isConflict());
    }

    @Test
    void returns403WhenOwnerBooksForAnotherOwnersPet() throws Exception {
        mockMvc.perform(post("/api/v1/appointments")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(clienteB.getIdUser(), "CLIENTE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(petA, slot1)))
                .andExpect(status().isForbidden());
    }

    @Test
    void returns403WhenOwnerReadsAnotherOwnersAppointment() throws Exception {
        Appointment citaDeA = support.createAppointment(petA, clienteA, slot1, "PENDIENTE");

        mockMvc.perform(get("/api/v1/appointments/{id}", citaDeA.getIdAppointment())
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(clienteB.getIdUser(), "CLIENTE")))
                .andExpect(status().isForbidden());
    }

    @Test
    void ownerOnlyListsOwnAppointments() throws Exception {
        support.createAppointment(petA, clienteA, slot1, "PENDIENTE");

        mockMvc.perform(get("/api/v1/appointments")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(clienteB.getIdUser(), "CLIENTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void receptionistConfirmsPendingAppointment() throws Exception {
        Appointment cita = support.createAppointment(petA, clienteA, slot1, "PENDIENTE");

        mockMvc.perform(patch("/api/v1/appointments/{id}/confirm", cita.getIdAppointment())
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("recep-id", "RECEPCIONISTA")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusName").value("CONFIRMADA"));
    }

    @Test
    void returns403WhenOwnerTriesToConfirm() throws Exception {
        Appointment cita = support.createAppointment(petA, clienteA, slot1, "PENDIENTE");

        mockMvc.perform(patch("/api/v1/appointments/{id}/confirm", cita.getIdAppointment())
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(clienteA.getIdUser(), "CLIENTE")))
                .andExpect(status().isForbidden());
    }

    @Test
    void receptionistReschedulesAppointment() throws Exception {
        Appointment cita = support.createAppointment(petA, clienteA, slot1, "PENDIENTE");

        mockMvc.perform(patch("/api/v1/appointments/{id}/reschedule", cita.getIdAppointment())
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("recep-id", "RECEPCIONISTA"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scheduledAt\":\"" + iso(slot2) + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusName").value("REAGENDADA"));
    }

    @Test
    void returns409WhenRescheduleTargetIsTaken() throws Exception {
        Appointment cita = support.createAppointment(petA, clienteA, slot1, "PENDIENTE");
        support.createAppointment(petB, clienteB, slot2, "CONFIRMADA");

        mockMvc.perform(patch("/api/v1/appointments/{id}/reschedule", cita.getIdAppointment())
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("recep-id", "RECEPCIONISTA"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scheduledAt\":\"" + iso(slot2) + "\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void ownerReschedulesOwnAppointment() throws Exception {
        Appointment cita = support.createAppointment(petA, clienteA, slot1, "PENDIENTE");

        mockMvc.perform(patch("/api/v1/appointments/{id}/reschedule", cita.getIdAppointment())
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(clienteA.getIdUser(), "CLIENTE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scheduledAt\":\"" + iso(slot2) + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusName").value("REAGENDADA"));
    }

    @Test
    void returns403WhenOwnerReschedulesSomeoneElsesAppointment() throws Exception {
        Appointment citaDeB = support.createAppointment(petB, clienteB, slot1, "PENDIENTE");

        mockMvc.perform(patch("/api/v1/appointments/{id}/reschedule", citaDeB.getIdAppointment())
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(clienteA.getIdUser(), "CLIENTE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scheduledAt\":\"" + iso(slot2) + "\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void returns403WhenReceptionistAccessesUsers() throws Exception {
        mockMvc.perform(get("/api/v1/users")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer("recep-id", "RECEPCIONISTA")))
                .andExpect(status().isForbidden());
    }

    private String body(Pet pet, LocalDateTime at) {
        String serviceId = serviceRepository.findByName("Consulta").orElseThrow().getIdService();
        return "{\"petId\":\"" + pet.getIdPet() + "\",\"serviceId\":\"" + serviceId
                + "\",\"scheduledAt\":\"" + iso(at) + "\",\"reason\":\"Control\"}";
    }

    private String iso(LocalDateTime at) {
        return at.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    }
}
