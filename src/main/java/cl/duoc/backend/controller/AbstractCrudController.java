package cl.duoc.backend.controller;

import cl.duoc.backend.dto.ApiErrorDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.NOT_FOUND;

public abstract class AbstractCrudController<T, D> {
    protected abstract JpaRepository<T, String> repository();

    protected abstract D toDto(T entity);

    protected abstract T toEntity(D dto);

    protected abstract void updateEntity(T entity, D dto);

    protected abstract String id(T entity);

    @Operation(summary = "Listar registros", description = "Devuelve todos los registros disponibles del recurso.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado obtenido correctamente"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    @GetMapping
    public List<D> findAll() {
        return repository().findAll().stream().map(this::toDto).toList();
    }

    @Operation(summary = "Consultar registro por id", description = "Obtiene un registro específico por su identificador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Registro encontrado"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "404", description = "Recurso no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    @GetMapping("/{id}")
    public D findById(@Parameter(description = "Identificador único del recurso") @PathVariable String id) {
        return toDto(getEntity(id));
    }

    @Operation(summary = "Crear registro", description = "Crea un nuevo registro validando los campos requeridos.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Registro creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "404", description = "Entidad relacionada no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto con datos existentes", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    @PostMapping
    public ResponseEntity<D> create(@Valid @RequestBody D dto, HttpServletRequest request) {
        T saved = repository().save(toEntity(dto));
        URI location = URI.create(request.getRequestURL().toString() + "/" + id(saved));
        return ResponseEntity.created(location).body(toDto(saved));
    }

    @Operation(summary = "Actualizar registro", description = "Actualiza un registro existente por su identificador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Registro actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "404", description = "Recurso o entidad relacionada no encontrada", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto con datos existentes", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    @PutMapping("/{id}")
    public D update(
            @Parameter(description = "Identificador único del recurso") @PathVariable String id,
            @Valid @RequestBody D dto) {
        T entity = getEntity(id);
        updateEntity(entity, dto);
        return toDto(repository().save(entity));
    }

    @Operation(summary = "Eliminar registro", description = "Elimina un registro existente por su identificador.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Registro eliminado"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "404", description = "Recurso no encontrado", content = @Content(schema = @Schema(implementation = ApiErrorDto.class))),
            @ApiResponse(responseCode = "409", description = "No se puede eliminar por registros asociados", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@Parameter(description = "Identificador único del recurso") @PathVariable String id) {
        repository().delete(getEntity(id));
        return ResponseEntity.noContent().build();
    }

    protected T getEntity(String id) {
        return repository().findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Recurso no encontrado"));
    }
}
