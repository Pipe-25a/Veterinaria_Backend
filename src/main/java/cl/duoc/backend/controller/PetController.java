package cl.duoc.backend.controller;

import cl.duoc.backend.dto.PetDto;
import cl.duoc.backend.entity.Pet;
import cl.duoc.backend.exception.BusinessRuleException;
import cl.duoc.backend.repository.PetRepository;
import cl.duoc.backend.repository.UserRepository;
import cl.duoc.backend.security.CurrentUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;

@Tag(name = "Pets", description = "Mascotas y fichas de pacientes. El dueño (CLIENTE) solo accede a las suyas; "
        + "ADMIN y RECEPCIONISTA las administran todas; VETERINARIO las consulta.")
@RestController
@RequestMapping("/api/v1/pets")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO','CLIENTE')")
public class PetController extends AbstractCrudController<Pet, PetDto> {
    private final PetRepository petRepository;
    private final UserRepository userRepository;
    private final CurrentUserService currentUser;

    // ---------- Permisos y propiedad (el dueño sale siempre del token) ----------
    @GetMapping
    @Override
    @Operation(summary = "Listar mascotas", description = "El dueño recibe solo las suyas; el personal recibe todas.")
    public List<PetDto> findAll() {
        if (currentUser.isStaff()) {
            return super.findAll();
        }
        return petRepository.findByOwner_IdUser(currentUser.id()).stream().map(this::toDto).toList();
    }

    @Override
    @Operation(summary = "Consultar mascota por id", description = "403 si la mascota es de otro dueño.")
    public PetDto findById(@PathVariable String id) {
        Pet pet = getEntity(id);
        currentUser.requireOwnerOrStaff(ownerIdOf(pet));
        return toDto(pet);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','CLIENTE')")
    @Operation(summary = "Registrar mascota", description = "Un dueño siempre queda como dueño de la mascota (se ignora ownerId). "
            + "ADMIN y RECEPCIONISTA deben indicar ownerId.")
    public ResponseEntity<PetDto> create(@Valid @RequestBody PetDto dto, HttpServletRequest request) {
        if (!currentUser.isStaff()) {
            dto.setOwnerId(currentUser.id());
        } else if (dto.getOwnerId() == null || dto.getOwnerId().isBlank()) {
            throw new BusinessRuleException("La mascota debe tener un dueño (ownerId)");
        }
        return super.create(dto, request);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','CLIENTE')")
    @Operation(summary = "Editar mascota", description = "El dueño solo edita las suyas y no puede cambiar su dueño. 403 si es de otro dueño.")
    public PetDto update(@PathVariable String id, @Valid @RequestBody PetDto dto) {
        Pet pet = getEntity(id);
        currentUser.requireOwnerOrStaff(ownerIdOf(pet));
        if (!currentUser.isStaff() || dto.getOwnerId() == null || dto.getOwnerId().isBlank()) {
            dto.setOwnerId(ownerIdOf(pet));
        }
        return super.update(id, dto);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN','CLIENTE')")
    @Operation(summary = "Eliminar mascota", description = "El dueño solo elimina las suyas. 409 si tiene citas o atenciones asociadas.")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        Pet pet = getEntity(id);
        currentUser.requireOwnerOrStaff(ownerIdOf(pet));
        return super.delete(id);
    }

    private String ownerIdOf(Pet pet) {
        return pet.getOwner() == null ? null : pet.getOwner().getIdUser();
    }

    @Override
    protected JpaRepository<Pet, String> repository() {
        return petRepository;
    }

    @Override
    protected PetDto toDto(Pet entity) {
        PetDto dto = new PetDto();
        dto.setIdPet(entity.getIdPet());
        dto.setName(entity.getName());
        dto.setOwnerId(entity.getOwner() == null ? null : entity.getOwner().getIdUser());
        dto.setOwnerName(entity.getOwner() == null ? null : entity.getOwner().getUsername());
        dto.setOwnerName(entity.getOwner() == null ? null : entity.getOwner().getUsername());
        dto.setSpecies(entity.getSpecies());
        dto.setBreed(entity.getBreed());
        dto.setAge(entity.getAge());
        return dto;
    }

    @Override
    protected Pet toEntity(PetDto dto) {
        Pet entity = new Pet();
        updateEntity(entity, dto);
        return entity;
    }

    @Override
    protected void updateEntity(Pet entity, PetDto dto) {
        entity.setName(dto.getName());
        entity.setOwner(dto.getOwnerId() == null ? null
                : userRepository.findById(dto.getOwnerId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dueño no encontrado")));
        entity.setSpecies(dto.getSpecies());
        entity.setBreed(dto.getBreed());
        entity.setAge(dto.getAge());
    }

    @Override
    protected String id(Pet entity) {
        return entity.getIdPet();
    }
}
