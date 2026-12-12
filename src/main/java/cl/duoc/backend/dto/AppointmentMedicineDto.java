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

    @NotBlank(message = "La cita es obligatoria")
    private String appointmentId;

    @NotBlank(message = "El medicamento es obligatorio")
    private String medicineId;

    @Min(value = 1, message = "La cantidad debe ser al menos 1")
    private int quantity;

    @Size(max = 500, message = "Las instrucciones no pueden superar 500 caracteres")
    private String instructions;
}
