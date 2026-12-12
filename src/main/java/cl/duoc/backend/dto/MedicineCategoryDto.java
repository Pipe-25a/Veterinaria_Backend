package cl.duoc.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class MedicineCategoryDto {
    private String idMedicineCategory;

    @NotBlank
    @Size(max = 100)
    private String name;
}
