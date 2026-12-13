package cl.duoc.backend.dto;

import java.time.LocalDateTime;

public record NewPatientReportDto(
        String idPet,
        String name,
        String species,
        String breed,
        LocalDateTime firstAppointmentAt) {
}
