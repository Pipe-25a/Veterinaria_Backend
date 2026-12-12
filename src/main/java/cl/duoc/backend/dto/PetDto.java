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

    @NotBlank
    @Size(min = 2, max = 100)
    private String name;

    private String ownerId;

    @NotBlank
    @Size(max = 50)
    private String species;

    @Size(max = 100)
    private String breed;

    @Min(0)
    private Integer age;
}
