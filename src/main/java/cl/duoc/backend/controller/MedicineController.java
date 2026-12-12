package cl.duoc.backend.controller;

import cl.duoc.backend.dto.ApiErrorDto;
import cl.duoc.backend.dto.MedicineDto;
import cl.duoc.backend.entity.Medicine;
import cl.duoc.backend.repository.MedicineCategoryRepository;
import cl.duoc.backend.repository.MedicineRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;

@Tag(name = "Medicines", description = "Inventario de medicamentos y consulta de stock crítico. Lectura para personal; escritura solo ADMIN.")
@Validated
@RestController
@RequestMapping("/api/v1/medicines")
@RequiredArgsConstructor
public class MedicineController extends AbstractCrudController<Medicine, MedicineDto> {
    private final MedicineRepository medicineRepository;
    private final MedicineCategoryRepository categoryRepository;

    @Operation(summary = "Medicamentos con stock crítico", description = "Devuelve medicamentos activos cuyo stock sea menor o igual al umbral indicado. "
            + "Roles: ADMIN, VETERINARIO, RECEPCIONISTA.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de medicamentos en stock crítico"),
            @ApiResponse(responseCode = "400", description = "Umbral inválido (mínimo 0)", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    @GetMapping("/critical")
    public List<MedicineDto> findCritical(
            @Parameter(description = "Umbral máximo de stock (por defecto 5, mínimo 0)") @RequestParam(defaultValue = "5") @Min(0) int threshold) {
        return medicineRepository.findCritical(threshold).stream().map(this::toDto).toList();
    }

    @Override
    protected JpaRepository<Medicine, String> repository() {
        return medicineRepository;
    }

    @Override
    protected MedicineDto toDto(Medicine entity) {
        MedicineDto dto = new MedicineDto();
        dto.setIdMedicine(entity.getIdMedicine());
        dto.setCategoryId(entity.getCategory() == null ? null : entity.getCategory().getIdMedicineCategory());
        dto.setName(entity.getName());
        dto.setDescription(entity.getDescription());
        dto.setPrice(entity.getPrice());
        dto.setStock(entity.getStock());
        dto.setActive(entity.isActive());
        return dto;
    }

    @Override
    protected Medicine toEntity(MedicineDto dto) {
        Medicine entity = new Medicine();
        updateEntity(entity, dto);
        entity.setActive(dto.getActive() == null || dto.getActive());
        return entity;
    }

    @Override
    protected void updateEntity(Medicine entity, MedicineDto dto) {
        entity.setCategory(dto.getCategoryId() == null ? null : categoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoría de medicamento no encontrada")));
        entity.setName(dto.getName());
        entity.setDescription(dto.getDescription());
        entity.setPrice(dto.getPrice());
        entity.setStock(dto.getStock());
        if (dto.getActive() != null) {
            entity.setActive(dto.getActive());
        }
    }

    @Override
    protected String id(Medicine entity) {
        return entity.getIdMedicine();
    }
}
