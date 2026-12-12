package cl.duoc.backend.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AppointmentDto {
    private String idAppointment;

    @NotBlank
    private String petId;

    private String userId;

    @NotBlank
    private String serviceId;

    @NotNull
    @Future
    private LocalDateTime scheduledAt;

    private String statusId;
}
