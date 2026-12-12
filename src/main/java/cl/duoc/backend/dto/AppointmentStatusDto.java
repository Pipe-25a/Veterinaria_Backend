package cl.duoc.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AppointmentStatusDto {
    private String idAppointmentStatus;

    @NotBlank
    @Size(max = 100)
    private String name;
}
