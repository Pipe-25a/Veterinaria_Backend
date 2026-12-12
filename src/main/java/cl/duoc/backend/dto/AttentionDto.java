package cl.duoc.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AttentionDto {
    private String idAttention;

    @NotBlank
    private String appointmentId;

    @NotBlank
    @Size(max = 1000)
    private String diagnosis;

    @Size(max = 1000)
    private String treatment;

    @Size(max = 1000)
    private String observations;

    private LocalDateTime createdAt;
}
