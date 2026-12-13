package cl.duoc.backend.controller;

import cl.duoc.backend.dto.ApiErrorDto;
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
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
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
        + "ADMIN y VETERINARIO las gestionan; el dueño solo lee las de sus mascotas; RECEPCIONISTA las consulta y registra.")
@RestController
@RequestMapping("/api/v1/attentions")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','VETERINARIO','RECEPCIONISTA','CLIENTE')")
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
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de atenciones"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    public List<AttentionDto> findAll() {
        if (currentUser.isStaff()) {
            return super.findAll();
        }
        return attentionRepository.findByPet_Owner_IdUserOrderByCreatedAtDesc(currentUser.id())
                .stream().map(this::toDto).toList();
    }

    @Override
    @Operation(summary = "Consultar atención por id", description = "403 si la atención es de una mascota de otro dueño.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Atención encontrada"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o pertenece a otro dueño", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "404", description = "Atención no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    public AttentionDto findById(
            @Parameter(description = "Identificador único de la atención") @PathVariable String id) {
        Attention attention = getEntity(id);
        currentUser.requireOwnerOrStaff(ownerIdOf(attention.getPet()));
        return toDto(attention);
    }

    @Operation(summary = "Historial clínico de una mascota", description = "Atenciones de la mascota, de la más reciente a la más antigua. "
            + "Personal clínico o dueño de la mascota; 403 en otro caso.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Historial clínico obtenido"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "403", description = "La mascota pertenece a otro dueño o el rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "404", description = "Mascota no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    @GetMapping("/pet/{petId}")
    public List<AttentionDto> findByPet(
            @Parameter(description = "Identificador único de la mascota") @PathVariable String petId) {
        Pet pet = petRepository.findById(petId).orElseThrow(() -> ResourceNotFoundException.of("Mascota", petId));
        currentUser.requireOwnerOrStaff(ownerIdOf(pet));
        return attentionRepository.findByPet_IdPetOrderByCreatedAtDesc(petId).stream().map(this::toDto).toList();
    }

    // ---------- Escritura (solo personal clínico) ----------

    @Override
    @PreAuthorize("hasAnyRole('ADMIN','VETERINARIO','RECEPCIONISTA')")
    @Operation(summary = "Registrar atención", description = "Roles: ADMIN, VETERINARIO. Debe indicar petId o appointmentId. "
            + "El profesional que registra sale del token.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Atención registrada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "404", description = "Cita o mascota no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "422", description = "Falta petId/appointmentId o la cita no corresponde a la mascota", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    public ResponseEntity<AttentionDto> create(@Valid @RequestBody AttentionDto dto, HttpServletRequest request) {
        return super.create(dto, request);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN','VETERINARIO','RECEPCIONISTA')")
    @Operation(summary = "Editar atención", description = "Roles: ADMIN, VETERINARIO.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Atención actualizada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "404", description = "Atención, cita o mascota no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "422", description = "Regla clínica incumplida", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    public AttentionDto update(
            @Parameter(description = "Identificador único de la atención") @PathVariable String id,
            @Valid @RequestBody AttentionDto dto) {
        return super.update(id, dto);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN','VETERINARIO')")
    @Operation(summary = "Eliminar atención", description = "Roles: ADMIN, VETERINARIO.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Atención eliminada"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "404", description = "Atención no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    public ResponseEntity<Void> delete(
            @Parameter(description = "Identificador único de la atención") @PathVariable String id) {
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
