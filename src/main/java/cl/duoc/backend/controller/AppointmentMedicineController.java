package cl.duoc.backend.controller;

import cl.duoc.backend.dto.ApiErrorDto;
import cl.duoc.backend.dto.AppointmentMedicineDto;
import cl.duoc.backend.entity.AppointmentMedicine;
import cl.duoc.backend.entity.Pet;
import cl.duoc.backend.repository.AppointmentMedicineRepository;
import cl.duoc.backend.repository.AppointmentRepository;
import cl.duoc.backend.repository.MedicineRepository;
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
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;

@Tag(name = "AppointmentMedicines", description = "Medicamentos indicados en una cita. ADMIN y VETERINARIO los gestionan; "
        + "el dueño solo lee los de sus mascotas; RECEPCIONISTA no tiene acceso.")
@RestController
@RequestMapping("/api/v1/appointment-medicines")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','VETERINARIO','CLIENTE')")
public class AppointmentMedicineController extends AbstractCrudController<AppointmentMedicine, AppointmentMedicineDto> {
    private final AppointmentMedicineRepository appointmentMedicineRepository;
    private final AppointmentRepository appointmentRepository;
    private final MedicineRepository medicineRepository;
    private final CurrentUserService currentUser;

    @Override
    @Operation(summary = "Listar medicamentos de citas", description = "El personal clínico recibe todos; el dueño solo los de sus mascotas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de medicamentos de citas"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    public List<AppointmentMedicineDto> findAll() {
        if (currentUser.isClinical()) {
            return super.findAll();
        }
        return appointmentMedicineRepository.findByAppointment_Pet_Owner_IdUser(currentUser.id())
                .stream().map(this::toDto).toList();
    }

    @Override
    @Operation(summary = "Consultar medicamento de cita por id", description = "403 si pertenece a una mascota de otro dueño.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Registro encontrado"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso o pertenece a otro dueño", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "404", description = "Registro no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    public AppointmentMedicineDto findById(
            @Parameter(description = "Identificador único del medicamento de cita") @PathVariable String id) {
        AppointmentMedicine entity = getEntity(id);
        Pet pet = entity.getAppointment() == null ? null : entity.getAppointment().getPet();
        currentUser.requireOwnerOrClinical(pet == null || pet.getOwner() == null ? null : pet.getOwner().getIdUser());
        return toDto(entity);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN','VETERINARIO')")
    @Operation(summary = "Registrar medicamento en una cita", description = "Roles: ADMIN, VETERINARIO.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Medicamento de cita registrado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "404", description = "Cita o medicamento no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    public ResponseEntity<AppointmentMedicineDto> create(@Valid @RequestBody AppointmentMedicineDto dto,
            HttpServletRequest request) {
        return super.create(dto, request);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN','VETERINARIO')")
    @Operation(summary = "Editar medicamento de una cita", description = "Roles: ADMIN, VETERINARIO.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Medicamento de cita actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "404", description = "Registro, cita o medicamento no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    public AppointmentMedicineDto update(
            @Parameter(description = "Identificador único del medicamento de cita") @PathVariable String id,
            @Valid @RequestBody AppointmentMedicineDto dto) {
        return super.update(id, dto);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN','VETERINARIO')")
    @Operation(summary = "Eliminar medicamento de una cita", description = "Roles: ADMIN, VETERINARIO.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Medicamento de cita eliminado"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "404", description = "Registro no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    public ResponseEntity<Void> delete(
            @Parameter(description = "Identificador único del medicamento de cita") @PathVariable String id) {
        return super.delete(id);
    }

    @Override
    protected JpaRepository<AppointmentMedicine, String> repository() {
        return appointmentMedicineRepository;
    }

    @Override
    protected AppointmentMedicineDto toDto(AppointmentMedicine entity) {
        AppointmentMedicineDto dto = new AppointmentMedicineDto();
        dto.setIdAppointmentMedicine(entity.getIdAppointmentMedicine());
        dto.setAppointmentId(entity.getAppointment() == null ? null : entity.getAppointment().getIdAppointment());
        dto.setMedicineId(entity.getMedicine() == null ? null : entity.getMedicine().getIdMedicine());
        dto.setQuantity(entity.getQuantity());
        dto.setInstructions(entity.getInstructions());
        return dto;
    }

    @Override
    protected AppointmentMedicine toEntity(AppointmentMedicineDto dto) {
        AppointmentMedicine entity = new AppointmentMedicine();
        updateEntity(entity, dto);
        return entity;
    }

    @Override
    protected void updateEntity(AppointmentMedicine entity, AppointmentMedicineDto dto) {
        entity.setAppointment(dto.getAppointmentId() == null ? null
                : appointmentRepository.findById(dto.getAppointmentId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cita no encontrada")));
        entity.setMedicine(dto.getMedicineId() == null ? null
                : medicineRepository.findById(dto.getMedicineId())
                        .orElseThrow(
                                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medicamento no encontrado")));
        entity.setQuantity(dto.getQuantity());
        entity.setInstructions(dto.getInstructions());
    }

    @Override
    protected String id(AppointmentMedicine entity) {
        return entity.getIdAppointmentMedicine();
    }
}
