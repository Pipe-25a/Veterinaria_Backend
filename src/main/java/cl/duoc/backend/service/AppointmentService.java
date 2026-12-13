package cl.duoc.backend.service;

import cl.duoc.backend.dto.AppointmentDto;
import cl.duoc.backend.dto.AppointmentRequestDto;
import cl.duoc.backend.dto.AvailabilitySlotDto;
import cl.duoc.backend.entity.Appointment;
import cl.duoc.backend.entity.AppointmentStatus;
import cl.duoc.backend.entity.Pet;
import cl.duoc.backend.entity.User;
import cl.duoc.backend.entity.VeterinaryService;
import cl.duoc.backend.exception.BusinessRuleException;
import cl.duoc.backend.exception.ConflictException;
import cl.duoc.backend.exception.ResourceNotFoundException;
import cl.duoc.backend.repository.AppointmentRepository;
import cl.duoc.backend.repository.AppointmentStatusRepository;
import cl.duoc.backend.repository.PetRepository;
import cl.duoc.backend.repository.VeterinaryServiceRepository;
import cl.duoc.backend.security.CurrentUserService;
import jakarta.annotation.PostConstruct;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Reglas de negocio de las citas:
 * <ul>
 * <li>Estado inicial PENDIENTE (lo fija el servidor, nunca el cliente).</li>
 * <li>Flujo: PENDIENTE → CONFIRMADA; PENDIENTE/CONFIRMADA/REAGENDADA →
 * REAGENDADA o CANCELADA.</li>
 * <li>Un horario solo admite una cita activa (PENDIENTE, CONFIRMADA o
 * REAGENDADA): si está ocupado, 409.</li>
 * <li>El dueño solo ve y cancela sus propias citas; el personal confirma y
 * reagenda.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class AppointmentService {

    public static final String PENDING = "PENDIENTE";
    public static final String CONFIRMED = "CONFIRMADA";
    public static final String RESCHEDULED = "REAGENDADA";
    public static final String CANCELLED = "CANCELADA";

    /** Estados que ocupan un horario de la agenda. */
    private static final Set<String> OCCUPYING = Set.of(PENDING, CONFIRMED, RESCHEDULED);

    private final AppointmentRepository appointmentRepository;
    private final PetRepository petRepository;
    private final VeterinaryServiceRepository serviceRepository;
    private final AppointmentStatusRepository statusRepository;
    private final CurrentUserService currentUser;

    @Value("${app.agenda.zone:America/Santiago}")
    private String zoneId;

    @Value("${app.agenda.open:09:00}")
    private String openTimeText;

    @Value("${app.agenda.close:18:00}")
    private String closeTimeText;

    @Value("${app.agenda.slot-minutes:30}")
    private int slotMinutes;

    @Value("${app.agenda.closed-days:SUNDAY}")
    private String closedDaysText;

    private ZoneId zone;
    private LocalTime openTime;
    private LocalTime closeTime;
    private Set<DayOfWeek> closedDays;

    @PostConstruct
    void init() {
        zone = ZoneId.of(zoneId);
        openTime = LocalTime.parse(openTimeText);
        closeTime = LocalTime.parse(closeTimeText);
        closedDays = Arrays.stream(closedDaysText.split(","))
                .map(String::trim)
                .filter(text -> !text.isEmpty())
                .map(text -> DayOfWeek.valueOf(text.toUpperCase()))
                .collect(Collectors.toSet());
        if (slotMinutes <= 0 || !openTime.isBefore(closeTime)) {
            throw new IllegalStateException("Configuración de agenda inválida (app.agenda.*)");
        }
    }

    // ---------- Consultas ----------

    @Transactional(readOnly = true)
    public List<AppointmentDto> list(LocalDate date, String statusName) {
        List<Appointment> base = currentUser.isStaff()
                ? appointmentRepository.findAll().stream()
                        .sorted(Comparator.comparing(Appointment::getScheduledAt,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                        .toList()
                : appointmentRepository.findByUser_IdUserOrderByScheduledAtDesc(currentUser.id());

        return base.stream()
                .filter(a -> date == null
                        || (a.getScheduledAt() != null && a.getScheduledAt().toLocalDate().equals(date)))
                .filter(a -> statusName == null || statusName.isBlank()
                        || (a.getStatus() != null && a.getStatus().getName().equalsIgnoreCase(statusName)))
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public AppointmentDto get(String id) {
        Appointment appointment = load(id);
        requireAccess(appointment);
        return toDto(appointment);
    }

    @Transactional(readOnly = true)
    public AppointmentDto getByReceipt(String receiptCode) {
        Appointment appointment = appointmentRepository.findByReceiptCode(receiptCode)
                .orElseThrow(() -> ResourceNotFoundException.of("Comprobante", receiptCode));
        requireAccess(appointment);
        return toDto(appointment);
    }

    /** Bloques de atención del día indicado y si cada uno está libre u ocupado. */
    @Transactional(readOnly = true)
    public List<AvailabilitySlotDto> availability(LocalDate date, String serviceId) {
        if (serviceId != null && !serviceId.isBlank() && !serviceRepository.existsById(serviceId)) {
            throw ResourceNotFoundException.of("Servicio", serviceId);
        }
        if (closedDays.contains(date.getDayOfWeek())) {
            return List.of();
        }

        Set<LocalDateTime> taken = appointmentRepository
                .findByScheduledAtBetweenAndStatus_NameIn(
                        date.atStartOfDay(), date.plusDays(1).atStartOfDay().minusNanos(1), OCCUPYING)
                .stream()
                .map(Appointment::getScheduledAt)
                .collect(Collectors.toCollection(HashSet::new));

        LocalDateTime now = LocalDateTime.now(zone);
        List<AvailabilitySlotDto> slots = new ArrayList<>();
        for (LocalTime t = openTime; t.isBefore(closeTime)
                && !t.plusMinutes(slotMinutes).isAfter(closeTime); t = t.plusMinutes(slotMinutes)) {
            LocalDateTime start = date.atTime(t);
            boolean free = start.isAfter(now) && !taken.contains(start);
            slots.add(new AvailabilitySlotDto(start, start.plusMinutes(slotMinutes), free));
        }
        return slots;
    }

    // ---------- Operaciones ----------

    @Transactional
    public AppointmentDto create(AppointmentRequestDto request) {
        Pet pet = petRepository.findById(request.petId())
                .orElseThrow(() -> ResourceNotFoundException.of("Mascota", request.petId()));
        User owner = pet.getOwner();
        if (owner == null) {
            throw new BusinessRuleException("La mascota no tiene un dueño asociado");
        }
        // Un dueño solo puede pedir citas para sus mascotas; el personal puede pedirlas
        // por el dueño.
        currentUser.requireOwnerOrStaff(owner.getIdUser());

        VeterinaryService service = serviceRepository.findById(request.serviceId())
                .orElseThrow(() -> ResourceNotFoundException.of("Servicio", request.serviceId()));

        validateSlot(request.scheduledAt());
        assertSlotFree(request.scheduledAt(), null);

        Appointment appointment = new Appointment();
        appointment.setPet(pet);
        appointment.setUser(owner);
        appointment.setService(service);
        appointment.setScheduledAt(request.scheduledAt());
        appointment.setReason(request.reason());
        appointment.setStatus(status(PENDING));
        appointment.setReceiptCode(newReceiptCode());
        return toDto(appointmentRepository.saveAndFlush(appointment));
    }

    @Transactional
    public AppointmentDto confirm(String id) {
        Appointment appointment = load(id);
        String current = statusName(appointment);
        if (!PENDING.equals(current) && !RESCHEDULED.equals(current)) {
            throw new ConflictException("No se puede confirmar una cita en estado " + current);
        }
        // Otra cita pudo ocupar el horario mientras esta esperaba.
        assertSlotFree(appointment.getScheduledAt(), appointment.getIdAppointment());
        appointment.setStatus(status(CONFIRMED));
        return toDto(appointmentRepository.save(appointment));
    }

    @Transactional
    public AppointmentDto reschedule(String id, LocalDateTime newDate) {
        Appointment appointment = load(id);
        requireAccess(appointment);
        String current = statusName(appointment);
        if (!OCCUPYING.contains(current)) {
            throw new ConflictException("No se puede reagendar una cita en estado " + current);
        }
        if (newDate.equals(appointment.getScheduledAt())) {
            throw new BusinessRuleException("El nuevo horario es igual al actual");
        }
        validateSlot(newDate);
        assertSlotFree(newDate, appointment.getIdAppointment());

        appointment.setScheduledAt(newDate);
        appointment.setStatus(status(RESCHEDULED));
        return toDto(appointmentRepository.save(appointment));
    }

    @Transactional
    public AppointmentDto cancel(String id) {
        Appointment appointment = load(id);
        requireAccess(appointment);
        String current = statusName(appointment);
        if (!OCCUPYING.contains(current)) {
            throw new ConflictException("No se puede cancelar una cita en estado " + current);
        }
        appointment.setStatus(status(CANCELLED));
        return toDto(appointmentRepository.save(appointment));
    }

    @Transactional
    public void delete(String id) {
        appointmentRepository.delete(load(id));
    }

    // ---------- Reglas internas ----------

    /**
     * Fecha futura, dentro del horario de atención, día hábil y alineada a los
     * bloques de la agenda.
     */
    private void validateSlot(LocalDateTime at) {
        if (!at.isAfter(LocalDateTime.now(zone))) {
            throw new BusinessRuleException("La fecha y hora de la cita deben ser futuras");
        }
        if (closedDays.contains(at.getDayOfWeek())) {
            throw new BusinessRuleException("La clínica no atiende el día " + at.getDayOfWeek());
        }
        LocalTime time = at.toLocalTime();
        boolean insideHours = !time.isBefore(openTime) && !time.plusMinutes(slotMinutes).isAfter(closeTime);
        boolean aligned = at.getSecond() == 0 && at.getNano() == 0
                && Duration.between(openTime, time).toMinutes() % slotMinutes == 0;
        if (!insideHours || !aligned) {
            throw new BusinessRuleException("Horario fuera de la agenda: atendemos entre " + openTime + " y "
                    + closeTime + " en bloques de " + slotMinutes + " minutos");
        }
    }

    /** Lanza 409 si ya hay otra cita activa en ese horario. */
    private void assertSlotFree(LocalDateTime at, String excludeId) {
        boolean taken = excludeId == null
                ? appointmentRepository.existsByScheduledAtAndStatus_NameIn(at, OCCUPYING)
                : appointmentRepository.existsByScheduledAtAndStatus_NameInAndIdAppointmentNot(
                        at, OCCUPYING, excludeId);
        if (taken) {
            throw new ConflictException("El horario " + at.format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"))
                    + " ya está ocupado");
        }
    }

    private void requireAccess(Appointment appointment) {
        currentUser.requireOwnerOrStaff(appointment.getUser() == null ? null : appointment.getUser().getIdUser());
    }

    private Appointment load(String id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Cita", id));
    }

    private AppointmentStatus status(String name) {
        return statusRepository.findByName(name)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Estado de cita '" + name + "' no configurado en la base de datos"));
    }

    private String statusName(Appointment appointment) {
        return appointment.getStatus() == null ? "SIN_ESTADO" : appointment.getStatus().getName();
    }

    private String newReceiptCode() {
        String day = LocalDate.now(zone).format(DateTimeFormatter.BASIC_ISO_DATE);
        String code;
        do {
            code = "CIT-" + day + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        } while (appointmentRepository.existsByReceiptCode(code));
        return code;
    }

    public AppointmentDto toDto(Appointment entity) {
        AppointmentDto dto = new AppointmentDto();
        dto.setIdAppointment(entity.getIdAppointment());
        if (entity.getPet() != null) {
            dto.setPetId(entity.getPet().getIdPet());
            dto.setPetName(entity.getPet().getName());
        }
        dto.setUserId(entity.getUser() == null ? null : entity.getUser().getIdUser());
        dto.setOwnerName(entity.getUser() == null ? null : entity.getUser().getUsername());
        dto.setOwnerName(entity.getUser() == null ? null : entity.getUser().getUsername());
        if (entity.getService() != null) {
            dto.setServiceId(entity.getService().getIdService());
            dto.setServiceName(entity.getService().getName());
        }
        dto.setScheduledAt(entity.getScheduledAt());
        if (entity.getStatus() != null) {
            dto.setStatusId(entity.getStatus().getIdAppointmentStatus());
            dto.setStatusName(entity.getStatus().getName());
        }
        dto.setReason(entity.getReason());
        dto.setReceiptCode(entity.getReceiptCode());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }
}
