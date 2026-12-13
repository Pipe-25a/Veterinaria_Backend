package cl.duoc.backend.controller;

import cl.duoc.backend.dto.ApiErrorDto;
import cl.duoc.backend.dto.AttentionByPeriodDto;
import cl.duoc.backend.dto.AttentionByStatusDto;
import cl.duoc.backend.dto.NewPatientReportDto;
import cl.duoc.backend.repository.AttentionRepository;
import cl.duoc.backend.repository.PetRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Tag(name = "Reports", description = "Reportes clínicos y operativos. Roles: ADMIN, VETERINARIO, RECEPCIONISTA.")
@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','VETERINARIO','RECEPCIONISTA')")
public class ReportController {
    private final AttentionRepository attentionRepository;
    private final PetRepository petRepository;

    @Operation(summary = "Atenciones por período", description = "Lista atenciones cuya fecha de creación está dentro del rango [from, to]. "
            + "Roles: ADMIN, VETERINARIO, RECEPCIONISTA.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reporte generado"),
            @ApiResponse(responseCode = "400", description = "Fechas faltantes, formato inválido o from > to", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    @GetMapping({ "/attentions/by-period", "/attentions-by-period" })
    public List<AttentionByPeriodDto> attentionsByPeriod(
            @Parameter(description = "Fecha inicial ISO (YYYY-MM-DD)", required = true) @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Fecha final ISO (YYYY-MM-DD)", required = true) @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(description = "Filtro opcional por estado de la cita (PENDIENTE, CONFIRMADA, REAGENDADA, COMPLETADA, CANCELADA)") @RequestParam(required = false) String status,
            @Parameter(description = "Alias de 'status'") @RequestParam(required = false) String estado) {
        validateDateRange(from, to);
        String filter = firstNonBlank(status, estado);
        return attentionRepository.findAttentionsByPeriod(
                from.atStartOfDay(),
                to.plusDays(1).atStartOfDay())
                .stream()
                .filter(a -> filter == null
                        || (a.statusName() != null && a.statusName().equalsIgnoreCase(filter)))
                .toList();
    }

    @Operation(summary = "Atenciones por estado", description = "Cantidad de atenciones agrupadas por estado de la cita asociada. "
            + "Roles: ADMIN, VETERINARIO, RECEPCIONISTA.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reporte generado"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    @GetMapping({ "/attentions/by-status", "/attentions-by-status" })
    public List<AttentionByStatusDto> attentionsByStatus(
            @Parameter(description = "Filtro opcional: devuelve solo este estado") @RequestParam(required = false) String status,
            @Parameter(description = "Alias de 'status'") @RequestParam(required = false) String estado) {
        String filter = firstNonBlank(status, estado);
        return attentionRepository.countAttentionsByStatus().stream()
                .filter(r -> filter == null || r.status().equalsIgnoreCase(filter))
                .toList();
    }

    @Operation(summary = "Pacientes nuevos por período", description = "Lista mascotas cuya primera cita (MIN scheduledAt) cae dentro del rango [from, to]. "
            + "Roles: ADMIN, VETERINARIO, RECEPCIONISTA.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reporte generado"),
            @ApiResponse(responseCode = "400", description = "Fechas faltantes, formato inválido o from > to", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    @GetMapping("/new-patients")
    public List<NewPatientReportDto> newPatients(
            @Parameter(description = "Fecha inicial ISO (YYYY-MM-DD)", required = true) @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Fecha final ISO (YYYY-MM-DD)", required = true) @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        validateDateRange(from, to);
        return petRepository.findNewPatientsByFirstAppointment(
                from.atStartOfDay(),
                to.plusDays(1).atStartOfDay());
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }

    private void validateDateRange(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha 'from' no puede ser posterior a 'to'");
        }
    }
}
