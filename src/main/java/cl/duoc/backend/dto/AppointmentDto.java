package cl.duoc.backend.dto;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Respuesta de una cita. Incluye el comprobante y los nombres para mostrar en
 * el frontend.
 */
@Getter
@Setter
@NoArgsConstructor
public class AppointmentDto {
    private String idAppointment;
    private String petId;
    private String petName;
    private String userId;
    private String ownerName;
    private String serviceId;
    private String serviceName;
    private LocalDateTime scheduledAt;
    private String statusId;
    private String statusName;
    private String reason;
    private String receiptCode;
    private LocalDateTime createdAt;
}
