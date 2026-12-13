package cl.duoc.backend.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PetDto {
    private String idPet;

    @NotBlank(message = "El nombre de la mascota es obligatorio")
    @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
    private String name;

    private String ownerId;
    private String ownerName;

    @NotBlank(message = "La especie es obligatoria")
    @Size(max = 50, message = "La especie no puede superar 50 caracteres")
    private String species;

    @Size(max = 100, message = "La raza no puede superar 100 caracteres")
    private String breed;

    @Min(value = 0, message = "La edad no puede ser negativa")
    private Integer age;
}
