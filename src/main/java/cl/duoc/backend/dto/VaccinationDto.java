package cl.duoc.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class VaccinationDto {
    private String idVaccination;

    @NotBlank
    private String petId;

    @NotBlank
    @Size(max = 100)
    private String name;

    private LocalDate appliedAt;
    private LocalDate nextDueDate;
}
