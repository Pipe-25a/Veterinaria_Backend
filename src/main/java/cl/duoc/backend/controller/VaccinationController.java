package cl.duoc.backend.controller;

import cl.duoc.backend.dto.VaccinationDto;
import cl.duoc.backend.entity.Pet;
import cl.duoc.backend.entity.Vaccination;
import cl.duoc.backend.exception.BusinessRuleException;
import cl.duoc.backend.exception.ResourceNotFoundException;
import cl.duoc.backend.repository.PetRepository;
import cl.duoc.backend.repository.UserRepository;
import cl.duoc.backend.repository.VaccinationRepository;
import cl.duoc.backend.security.CurrentUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Vaccinations", description = "Historial de vacunación. ADMIN y VETERINARIO lo gestionan; "
        + "el dueño solo lee el de sus mascotas; RECEPCIONISTA solo consulta próximas vacunas.")
@Validated
@RestController
@RequestMapping("/api/v1/vaccinations")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','VETERINARIO','CLIENTE')")
public class VaccinationController extends AbstractCrudController<Vaccination, VaccinationDto> {
    private final VaccinationRepository vaccinationRepository;
    private final PetRepository petRepository;
    private final UserRepository userRepository;
    private final CurrentUserService currentUser;

    @Override
    protected JpaRepository<Vaccination, String> repository() {
        return vaccinationRepository;
    }

    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA','VETERINARIO','CLIENTE')")
    @Operation(summary = "Próximas vacunas por vencer", description = "Devuelve vacunas con vencimiento (expiresAt) entre hoy y hoy + days. "
            + "El personal ve todas; un CLIENTE solo las de sus mascotas.")
    @GetMapping("/upcoming")
    public List<VaccinationDto> findUpcoming(
            @Parameter(description = "Cantidad de días hacia adelante desde hoy (por defecto 30, mínimo 1)") @RequestParam(defaultValue = "30") @Min(1) int days) {
        LocalDate today = LocalDate.now();
        LocalDate limit = today.plusDays(days);
        List<Vaccination> results = currentUser.isStaff()
                ? vaccinationRepository.findUpcoming(today, limit)
                : vaccinationRepository.findUpcomingByOwnerId(today, limit, currentUser.id());
        return results.stream().map(this::toDto).toList();
    }

    @Override
    @Operation(summary = "Listar vacunas", description = "El personal clínico recibe todas; el dueño solo las de sus mascotas.")
    public List<VaccinationDto> findAll() {
        if (currentUser.isClinical()) {
            return super.findAll();
        }
        return vaccinationRepository.findByPet_Owner_IdUserOrderByAppliedAtDesc(currentUser.id())
                .stream().map(this::toDto).toList();
    }

    @Override
    @Operation(summary = "Consultar vacuna por id", description = "403 si la vacuna es de una mascota de otro dueño.")
    public VaccinationDto findById(@PathVariable String id) {
        Vaccination vaccination = getEntity(id);
        currentUser.requireOwnerOrClinical(ownerIdOf(vaccination.getPet()));
        return toDto(vaccination);
    }

    @Operation(summary = "Vacunas de una mascota", description = "De la más reciente a la más antigua. Personal clínico o dueño de la mascota; 403 en otro caso.")
    @GetMapping("/pet/{petId}")
    public List<VaccinationDto> findByPet(@PathVariable String petId) {
        Pet pet = petRepository.findById(petId).orElseThrow(() -> ResourceNotFoundException.of("Mascota", petId));
        currentUser.requireOwnerOrClinical(ownerIdOf(pet));
        return vaccinationRepository.findByPet_IdPetOrderByAppliedAtDesc(petId).stream().map(this::toDto).toList();
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN','VETERINARIO')")
    @Operation(summary = "Registrar vacuna", description = "Roles: ADMIN, VETERINARIO. La fecha de vencimiento debe ser posterior a la de aplicación.")
    public ResponseEntity<VaccinationDto> create(@Valid @RequestBody VaccinationDto dto, HttpServletRequest request) {
        return super.create(dto, request);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN','VETERINARIO')")
    @Operation(summary = "Editar vacuna", description = "Roles: ADMIN, VETERINARIO.")
    public VaccinationDto update(@PathVariable String id, @Valid @RequestBody VaccinationDto dto) {
        return super.update(id, dto);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN','VETERINARIO')")
    @Operation(summary = "Eliminar vacuna", description = "Roles: ADMIN, VETERINARIO.")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        return super.delete(id);
    }

    @Override
    protected VaccinationDto toDto(Vaccination entity) {
        VaccinationDto dto = new VaccinationDto();
        dto.setIdVaccination(entity.getIdVaccination());
        dto.setPetId(entity.getPet() == null ? null : entity.getPet().getIdPet());
        dto.setName(entity.getName());
        dto.setAppliedAt(entity.getAppliedAt());
        dto.setExpiresAt(entity.getExpiresAt());
        dto.setNotes(entity.getNotes());
        dto.setRegisteredById(entity.getRegisteredBy() == null ? null : entity.getRegisteredBy().getIdUser());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }

    /** Solo se invoca al crear: aquí se fija quién registró la vacuna. */
    @Override
    protected Vaccination toEntity(VaccinationDto dto) {
        Vaccination entity = new Vaccination();
        updateEntity(entity, dto);
        entity.setRegisteredBy(userRepository.findById(currentUser.id()).orElse(null));
        return entity;
    }

    @Override
    protected void updateEntity(Vaccination entity, VaccinationDto dto) {
        if (!dto.getExpiresAt().isAfter(dto.getAppliedAt())) {
            throw new BusinessRuleException("La fecha de vencimiento debe ser posterior a la de aplicación");
        }
        if (dto.getAppliedAt().isAfter(LocalDate.now())) {
            throw new BusinessRuleException("La fecha de aplicación no puede ser futura");
        }
        entity.setPet(petRepository.findById(dto.getPetId())
                .orElseThrow(() -> ResourceNotFoundException.of("Mascota", dto.getPetId())));
        entity.setName(dto.getName());
        entity.setAppliedAt(dto.getAppliedAt());
        entity.setExpiresAt(dto.getExpiresAt());
        entity.setNotes(dto.getNotes());
    }

    @Override
    protected String id(Vaccination entity) {
        return entity.getIdVaccination();
    }

    private String ownerIdOf(Pet pet) {
        return pet == null || pet.getOwner() == null ? null : pet.getOwner().getIdUser();
    }
}
