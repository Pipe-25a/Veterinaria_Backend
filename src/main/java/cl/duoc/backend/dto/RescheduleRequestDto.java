package cl.duoc.backend.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

/** Nuevo horario propuesto para una cita. */
public record RescheduleRequestDto(
        @NotNull(message = "La nueva fecha y hora son obligatorias") LocalDateTime scheduledAt) {
}
