package cl.duoc.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

/**
 * Solicitud de una cita. No incluye dueño ni estado: el dueño se deduce de la mascota
 * (y del token) y el estado inicial (PENDIENTE) lo fija el servidor.
 */
public record AppointmentRequestDto(
        @NotBlank(message = "La mascota es obligatoria") String petId,
        @NotBlank(message = "El servicio es obligatorio") String serviceId,
        @NotNull(message = "La fecha y hora son obligatorias") LocalDateTime scheduledAt,
        @Size(max = 500, message = "El motivo no puede superar 500 caracteres") String reason) {
}
