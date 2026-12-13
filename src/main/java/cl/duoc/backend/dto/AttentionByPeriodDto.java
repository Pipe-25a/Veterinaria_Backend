package cl.duoc.backend.dto;

import java.time.LocalDateTime;

public record AttentionByPeriodDto(
        String idAttention,
        String appointmentId,
        String petName,
        String diagnosis,
        String treatment,
        String observations,
        LocalDateTime createdAt,
        String statusName) {
}
