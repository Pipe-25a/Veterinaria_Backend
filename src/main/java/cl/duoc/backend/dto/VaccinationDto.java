package cl.duoc.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class VaccinationDto {
    private String idVaccination;

    @NotBlank(message = "La mascota es obligatoria")
    private String petId;

    @NotBlank(message = "El nombre de la vacuna es obligatorio")
    @Size(max = 120)
    private String name;

    @NotNull(message = "La fecha de aplicación es obligatoria")
    private LocalDate appliedAt;

    @NotNull(message = "La fecha de vencimiento es obligatoria")
    private LocalDate expiresAt;

    @Size(max = 500)
    private String notes;

    /** Solo lectura: lo asigna el servidor desde el token. */
    private String registeredById;

    private LocalDateTime createdAt;
}
