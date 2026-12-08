package cl.duoc.backend.dto;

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
    private String diagnosis;
    private String treatment;
    private String observations;
    private LocalDate nextCheckup;
    /** Solo lectura: lo asigna el servidor desde el token. */
    private String registeredById;
    private LocalDateTime createdAt;
}
