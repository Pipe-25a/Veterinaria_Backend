package cl.duoc.backend.controller;

import cl.duoc.backend.dto.ApiErrorDto;
import cl.duoc.backend.dto.AppointmentDto;
import cl.duoc.backend.dto.AppointmentRequestDto;
import cl.duoc.backend.dto.AvailabilitySlotDto;
import cl.duoc.backend.dto.RescheduleRequestDto;
import cl.duoc.backend.service.AppointmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Tag(name = "Appointments", description = "Citas: solicitud, comprobante, disponibilidad, confirmación, reagendamiento y cancelación.")
@RestController
@RequestMapping("/api/v1/appointments")
@RequiredArgsConstructor
public class AppointmentController {

        private static final String ALL_ROLES = "hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO','CLIENTE')";
        private static final String STAFF = "hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO')";

        private final AppointmentService appointmentService;

        @Operation(summary = "Listar citas", description = "El dueño (CLIENTE) recibe solo sus citas. El personal recibe todas y puede "
                        + "filtrar por fecha (yyyy-MM-dd) y por estado (PENDIENTE, CONFIRMADA, REAGENDADA, CANCELADA).")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Lista de citas"),
                        @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
        })
        @PreAuthorize(ALL_ROLES)
        @GetMapping
        public List<AppointmentDto> findAll(
                        @Parameter(description = "Filtrar por fecha (yyyy-MM-dd)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                        @Parameter(description = "Filtrar por estado (PENDIENTE, CONFIRMADA, REAGENDADA, CANCELADA)") @RequestParam(required = false) String status) {
                return appointmentService.list(date, status);
        }

        @Operation(summary = "Disponibilidad de horarios", description = "Devuelve los bloques del día indicado (yyyy-MM-dd) y si cada uno está libre. "
                        + "serviceId es opcional: la agenda es única para la clínica.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Bloques del día (vacío si la clínica no atiende ese día)"),
                        @ApiResponse(responseCode = "400", description = "Fecha faltante o formato inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "404", description = "Servicio no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
        })
        @PreAuthorize(ALL_ROLES)
        @GetMapping("/availability")
        public List<AvailabilitySlotDto> availability(
                        @Parameter(description = "Fecha a consultar (yyyy-MM-dd)", required = true) @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                        @Parameter(description = "Identificador opcional del servicio") @RequestParam(required = false) String serviceId) {
                return appointmentService.availability(date, serviceId);
        }

        @Operation(summary = "Consultar cita por id (comprobante)", description = "Solo el dueño de la cita o el personal.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Cita encontrada"),
                        @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "403", description = "La cita pertenece a otro dueño", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "404", description = "Cita no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
        })
        @PreAuthorize(ALL_ROLES)
        @GetMapping("/{id}")
        public AppointmentDto findById(
                        @Parameter(description = "Identificador único de la cita") @PathVariable String id) {
                return appointmentService.get(id);
        }

        @Operation(summary = "Consultar comprobante por código", description = "Recupera la cita a partir de su código de comprobante (ej. CIT-20261207-A1B2C3). "
                        + "Solo el dueño de la cita o el personal.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Comprobante encontrado"),
                        @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "403", description = "El comprobante pertenece a otro dueño", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "404", description = "Comprobante no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
        })
        @PreAuthorize(ALL_ROLES)
        @GetMapping("/receipt/{code}")
        public AppointmentDto findByReceipt(
                        @Parameter(description = "Código de comprobante de la cita") @PathVariable String code) {
                return appointmentService.getByReceipt(code);
        }

        @Operation(summary = "Solicitar cita", description = "Crea la cita en estado PENDIENTE y genera el comprobante. El dueño solo puede usar sus mascotas; "
                        + "el personal puede pedirla en nombre del dueño de la mascota. El horario debe estar libre y dentro de la agenda.")
        @ApiResponses({
                        @ApiResponse(responseCode = "201", description = "Cita creada (incluye receiptCode)"),
                        @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "403", description = "La mascota pertenece a otro dueño", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "404", description = "Mascota o servicio no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "409", description = "El horario ya está ocupado", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "422", description = "Fecha pasada, día sin atención u horario fuera de la agenda", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
        })
        @PreAuthorize(ALL_ROLES)
        @PostMapping
        public ResponseEntity<AppointmentDto> create(@Valid @RequestBody AppointmentRequestDto request) {
                AppointmentDto created = appointmentService.create(request);
                return ResponseEntity
                                .created(ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                                                .buildAndExpand(created.getIdAppointment()).toUri())
                                .body(created);
        }

        @Operation(summary = "Confirmar cita", description = "Pasa PENDIENTE o REAGENDADA a CONFIRMADA. Roles: ADMIN, RECEPCIONISTA, VETERINARIO.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Cita confirmada"),
                        @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "404", description = "Cita no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "409", description = "Estado inválido u horario ocupado por otra cita", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
        })
        @PreAuthorize(STAFF)
        @PatchMapping("/{id}/confirm")
        public AppointmentDto confirm(
                        @Parameter(description = "Identificador único de la cita") @PathVariable String id) {
                return appointmentService.confirm(id);
        }

        @Operation(summary = "Reagendar cita", description = "Propone un nuevo horario (estado REAGENDADA) y vuelve a validar que esté libre. "
                        + "Roles: ADMIN, RECEPCIONISTA, VETERINARIO.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Cita reagendada"),
                        @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "404", description = "Cita no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "409", description = "Estado inválido o nuevo horario ocupado", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "422", description = "Fecha pasada o fuera de la agenda", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
        })
        @PreAuthorize(ALL_ROLES)
        @PatchMapping("/{id}/reschedule")
        public AppointmentDto reschedule(
                        @Parameter(description = "Identificador único de la cita") @PathVariable String id,
                        @Valid @RequestBody RescheduleRequestDto request) {
                return appointmentService.reschedule(id, request.scheduledAt());
        }

        @Operation(summary = "Cancelar cita", description = "El dueño cancela solo sus citas; el personal puede cancelar cualquiera. "
                        + "Libera el horario.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Cita cancelada"),
                        @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "403", description = "La cita pertenece a otro dueño", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "404", description = "Cita no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "409", description = "La cita ya está cancelada o completada", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
        })
        @PreAuthorize(ALL_ROLES)
        @PatchMapping("/{id}/cancel")
        public AppointmentDto cancel(
                        @Parameter(description = "Identificador único de la cita") @PathVariable String id) {
                return appointmentService.cancel(id);
        }

        @Operation(summary = "Eliminar cita", description = "Eliminación física. Rol: ADMIN. Para anular una cita use /cancel.")
        @ApiResponses({
                        @ApiResponse(responseCode = "204", description = "Cita eliminada"),
                        @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "404", description = "Cita no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
                        @ApiResponse(responseCode = "409", description = "La cita tiene atenciones asociadas", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
        })
        @PreAuthorize("hasRole('ADMIN')")
        @DeleteMapping("/{id}")
        public ResponseEntity<Void> delete(
                        @Parameter(description = "Identificador único de la cita") @PathVariable String id) {
                appointmentService.delete(id);
                return ResponseEntity.noContent().build();
        }
}
