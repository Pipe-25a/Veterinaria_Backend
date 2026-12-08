package cl.duoc.backend.controller;

import cl.duoc.backend.dto.AttentionDto;
import cl.duoc.backend.entity.Appointment;
import cl.duoc.backend.entity.Attention;
import cl.duoc.backend.entity.Pet;
import cl.duoc.backend.exception.BusinessRuleException;
import cl.duoc.backend.exception.ResourceNotFoundException;
import cl.duoc.backend.repository.AppointmentRepository;
import cl.duoc.backend.repository.AttentionRepository;
import cl.duoc.backend.repository.PetRepository;
import cl.duoc.backend.repository.UserRepository;
import cl.duoc.backend.security.CurrentUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Attentions", description = "Fichas clínicas por consulta (diagnóstico, tratamiento, próximo control). "
        + "ADMIN y VETERINARIO las gestionan; el dueño solo lee las de sus mascotas; RECEPCIONISTA no tiene acceso.")
@RestController
@RequestMapping("/api/v1/attentions")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','VETERINARIO','CLIENTE')")
public class AttentionController extends AbstractCrudController<Attention, AttentionDto> {
    private final AttentionRepository attentionRepository;
    private final AppointmentRepository appointmentRepository;
    private final PetRepository petRepository;
    private final UserRepository userRepository;
    private final CurrentUserService currentUser;

    @Override
    protected JpaRepository<Attention, String> repository() {
        return attentionRepository;
    }

    // ---------- Lectura (el dueño solo ve las atenciones de sus mascotas)
    // ----------

    @Override
    @Operation(summary = "Listar atenciones", description = "El personal clínico recibe todas; el dueño solo las de sus mascotas.")
    public List<AttentionDto> findAll() {
        if (currentUser.isClinical()) {
            return super.findAll();
        }
        return attentionRepository.findByPet_Owner_IdUserOrderByCreatedAtDesc(currentUser.id())
                .stream().map(this::toDto).toList();
    }

    @Override
    @Operation(summary = "Consultar atención por id", description = "403 si la atención es de una mascota de otro dueño.")
    public AttentionDto findById(@PathVariable String id) {
        Attention attention = getEntity(id);
        currentUser.requireOwnerOrClinical(ownerIdOf(attention.getPet()));
        return toDto(attention);
    }

    @Operation(summary = "Historial clínico de una mascota", description = "Atenciones de la mascota, de la más reciente a la más antigua. "
            + "Personal clínico o dueño de la mascota; 403 en otro caso.")
    @GetMapping("/pet/{petId}")
    public List<AttentionDto> findByPet(@PathVariable String petId) {
        Pet pet = petRepository.findById(petId).orElseThrow(() -> ResourceNotFoundException.of("Mascota", petId));
        currentUser.requireOwnerOrClinical(ownerIdOf(pet));
        return attentionRepository.findByPet_IdPetOrderByCreatedAtDesc(petId).stream().map(this::toDto).toList();
    }

    // ---------- Escritura (solo personal clínico) ----------

    @Override
    @PreAuthorize("hasAnyRole('ADMIN','VETERINARIO')")
    @Operation(summary = "Registrar atención", description = "Roles: ADMIN, VETERINARIO. Debe indicar petId o appointmentId. "
            + "El profesional que registra sale del token.")
    public ResponseEntity<AttentionDto> create(@Valid @RequestBody AttentionDto dto, HttpServletRequest request) {
        return super.create(dto, request);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN','VETERINARIO')")
    @Operation(summary = "Editar atención", description = "Roles: ADMIN, VETERINARIO.")
    public AttentionDto update(@PathVariable String id, @Valid @RequestBody AttentionDto dto) {
        return super.update(id, dto);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN','VETERINARIO')")
    @Operation(summary = "Eliminar atención", description = "Roles: ADMIN, VETERINARIO.")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        return super.delete(id);
    }

    // ---------- Conversión ----------

    @Override
    protected AttentionDto toDto(Attention entity) {
        AttentionDto dto = new AttentionDto();
        dto.setIdAttention(entity.getIdAttention());
        dto.setAppointmentId(entity.getAppointment() == null ? null : entity.getAppointment().getIdAppointment());
        dto.setPetId(entity.getPet() == null ? null : entity.getPet().getIdPet());
        dto.setDiagnosis(entity.getDiagnosis());
        dto.setTreatment(entity.getTreatment());
        dto.setObservations(entity.getObservations());
        dto.setNextCheckup(entity.getNextCheckup());
        dto.setRegisteredById(entity.getRegisteredBy() == null ? null : entity.getRegisteredBy().getIdUser());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }

    /** Solo se invoca al crear: aquí se fija quién registró la atención. */
    @Override
    protected Attention toEntity(AttentionDto dto) {
        Attention entity = new Attention();
        updateEntity(entity, dto);
        entity.setRegisteredBy(userRepository.findById(currentUser.id()).orElse(null));
        return entity;
    }

    @Override
    protected void updateEntity(Attention entity, AttentionDto dto) {
        Appointment appointment = dto.getAppointmentId() == null || dto.getAppointmentId().isBlank() ? null
                : appointmentRepository.findById(dto.getAppointmentId())
                        .orElseThrow(() -> ResourceNotFoundException.of("Cita", dto.getAppointmentId()));
        Pet pet = dto.getPetId() == null || dto.getPetId().isBlank() ? null
                : petRepository.findById(dto.getPetId())
                        .orElseThrow(() -> ResourceNotFoundException.of("Mascota", dto.getPetId()));

        if (pet == null && appointment != null) {
            pet = appointment.getPet();
        }
        if (pet == null) {
            throw new BusinessRuleException(
                    "La atención debe asociarse a una mascota (petId) o a una cita (appointmentId)");
        }
        if (appointment != null && appointment.getPet() != null
                && !appointment.getPet().getIdPet().equals(pet.getIdPet())) {
            throw new BusinessRuleException("La cita indicada no corresponde a la mascota");
        }

        entity.setAppointment(appointment);
        entity.setPet(pet);
        entity.setDiagnosis(dto.getDiagnosis());
        entity.setTreatment(dto.getTreatment());
        entity.setObservations(dto.getObservations());
        entity.setNextCheckup(dto.getNextCheckup());
    }

    @Override
    protected String id(Attention entity) {
        return entity.getIdAttention();
    }

    private String ownerIdOf(Pet pet) {
        return pet == null || pet.getOwner() == null ? null : pet.getOwner().getIdUser();
    }
}
