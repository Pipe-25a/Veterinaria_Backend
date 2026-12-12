package cl.duoc.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AttentionDto {
    private String idAttention;
    /** Opcional si se indica petId. */
    private String appointmentId;
    /** Opcional si se indica appointmentId (se toma la mascota de la cita). */
    private String petId;

    @NotBlank(message = "El diagnóstico es obligatorio")
    @Size(max = 255, message = "El diagnóstico no puede superar 255 caracteres")
    private String diagnosis;

    @Size(max = 255, message = "El tratamiento no puede superar 255 caracteres")
    private String treatment;

    @Size(max = 255, message = "Las observaciones no pueden superar 255 caracteres")
    private String observations;

    private LocalDate nextCheckup;
    /** Solo lectura: lo asigna el servidor desde el token. */
    private String registeredById;
    private LocalDateTime createdAt;
}
