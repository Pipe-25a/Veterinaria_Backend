package cl.duoc.backend.controller;

import cl.duoc.backend.dto.ApiErrorDto;
import cl.duoc.backend.dto.VeterinaryServiceDto;
import cl.duoc.backend.entity.VeterinaryService;
import cl.duoc.backend.repository.ServiceCategoryRepository;
import cl.duoc.backend.repository.VeterinaryServiceRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;

@Tag(name = "Services", description = "Servicios veterinarios. Catálogo general de lectura pública; consulta de no disponibles para personal y escritura solo ADMIN.")
@RestController
@RequestMapping("/api/v1/services")
@RequiredArgsConstructor
public class VeterinaryServiceController extends AbstractCrudController<VeterinaryService, VeterinaryServiceDto> {
    private final VeterinaryServiceRepository serviceRepository;
    private final ServiceCategoryRepository categoryRepository;

    @Operation(summary = "Servicios no disponibles", description = "Devuelve los servicios marcados con available = false. Roles: ADMIN, VETERINARIO, RECEPCIONISTA.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de servicios no disponibles"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    @GetMapping("/unavailable")
    public List<VeterinaryServiceDto> findUnavailable() {
        return serviceRepository.findUnavailable().stream().map(this::toDto).toList();
    }

    @Override
    protected JpaRepository<VeterinaryService, String> repository() {
        return serviceRepository;
    }

    @Override
    protected VeterinaryServiceDto toDto(VeterinaryService entity) {
        VeterinaryServiceDto dto = new VeterinaryServiceDto();
        dto.setIdService(entity.getIdService());
        dto.setName(entity.getName());
        dto.setDescription(entity.getDescription());
        dto.setPrice(entity.getPrice());
        dto.setFeatured(entity.getFeatured());
        if (entity.getCategory() != null) {
            dto.setCategoryId(entity.getCategory().getIdServiceCategory());
            dto.setCategoryName(entity.getCategory().getName());
        }
        //dto.setCategoryId(entity.getCategory() == null ? null : entity.getCategory().getIdServiceCategory());
        dto.setAvailable(entity.getAvailable());
        return dto;
    }

    @Override
    protected VeterinaryService toEntity(VeterinaryServiceDto dto) {
        VeterinaryService entity = new VeterinaryService();
        updateEntity(entity, dto);
        return entity;
    }

    @Override
    protected void updateEntity(VeterinaryService entity, VeterinaryServiceDto dto) {
        entity.setName(dto.getName());
        entity.setDescription(dto.getDescription());
        entity.setPrice(dto.getPrice());
        entity.setFeatured(dto.getFeatured());
        entity.setCategory(dto.getCategoryId() == null ? null : categoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoría de servicio no encontrada")));
        entity.setAvailable(dto.getAvailable());
    }

    @Override
    protected String id(VeterinaryService entity) {
        return entity.getIdService();
    }
}
