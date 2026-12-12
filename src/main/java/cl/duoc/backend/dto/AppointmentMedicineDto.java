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
public class AppointmentMedicineDto {
    private String idAppointmentMedicine;

    @NotBlank
    private String appointmentId;

    @NotBlank
    private String medicineId;

    @Min(1)
    private int quantity;

    @Size(max = 500)
    private String instructions;
}
