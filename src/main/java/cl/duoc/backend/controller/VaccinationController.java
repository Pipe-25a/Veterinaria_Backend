package cl.duoc.backend.controller;

import cl.duoc.backend.dto.ApiErrorDto;
import cl.duoc.backend.dto.VaccinationDto;
import cl.duoc.backend.entity.Vaccination;
import cl.duoc.backend.repository.PetRepository;
import cl.duoc.backend.repository.VaccinationRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Tag(name = "Vaccinations", description = "Registro y consulta de vacunas próximas a vencer")
@Validated
@RestController
@RequestMapping("/api/v1/vaccinations")
@RequiredArgsConstructor
public class VaccinationController extends AbstractCrudController<Vaccination, VaccinationDto> {
    private final VaccinationRepository vaccinationRepository;
    private final PetRepository petRepository;

    /**
     * Lista las vacunas cuya próxima dosis vence entre hoy y hoy + days.
     * Un CLIENTE solo consulta vacunas asociadas a sus propias mascotas.
     */
    @Operation(summary = "Próximas vacunas", description = "Devuelve vacunas con próxima dosis entre hoy y hoy + days. "
            + "Un usuario CLIENTE solo ve vacunas de sus propias mascotas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de vacunas próximas"),
            @ApiResponse(responseCode = "400", description = "Parámetro days inválido (mínimo 1)", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    @GetMapping("/upcoming")
    public List<VaccinationDto> findUpcoming(
            @Parameter(description = "Cantidad de días hacia adelante desde hoy (por defecto 30, mínimo 1)") @RequestParam(defaultValue = "30") @Min(1) int days,
            Authentication authentication) {
        LocalDate today = LocalDate.now();
        LocalDate limit = today.plusDays(days);

        boolean esPersonalOAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()) || "ROLE_VETERINARIO".equals(a.getAuthority()));

        List<Vaccination> results = esPersonalOAdmin
                ? vaccinationRepository.findUpcoming(today, limit)
                : vaccinationRepository.findUpcomingByOwnerId(today, limit, authentication.getName());

        return results.stream().map(this::toDto).toList();
    }

    @Override
    protected JpaRepository<Vaccination, String> repository() {
        return vaccinationRepository;
    }

    @Override
    protected VaccinationDto toDto(Vaccination entity) {
        VaccinationDto dto = new VaccinationDto();
        dto.setIdVaccination(entity.getIdVaccination());
        dto.setPetId(entity.getPet() == null ? null : entity.getPet().getIdPet());
        dto.setName(entity.getName());
        dto.setAppliedAt(entity.getAppliedAt());
        dto.setNextDueDate(entity.getNextDueDate());
        return dto;
    }

    @Override
    protected Vaccination toEntity(VaccinationDto dto) {
        Vaccination entity = new Vaccination();
        updateEntity(entity, dto);
        return entity;
    }

    @Override
    protected void updateEntity(Vaccination entity, VaccinationDto dto) {
        entity.setPet(dto.getPetId() == null ? null : petRepository.findById(dto.getPetId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Mascota no encontrada")));
        entity.setName(dto.getName());
        entity.setAppliedAt(dto.getAppliedAt());
        entity.setNextDueDate(dto.getNextDueDate());
    }

    @Override
    protected String id(Vaccination entity) {
        return entity.getIdVaccination();
    }
}
