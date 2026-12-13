package cl.duoc.backend.dto;

import java.time.LocalDateTime;

/** Un bloque de la agenda y si está libre. */
public record AvailabilitySlotDto(LocalDateTime start, LocalDateTime end, boolean available) {
}
