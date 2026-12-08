package cl.duoc.backend.repository;

import cl.duoc.backend.entity.Appointment;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppointmentRepository extends JpaRepository<Appointment, String> {

    List<Appointment> findByUser_IdUserOrderByScheduledAtDesc(String userId);

    Optional<Appointment> findByReceiptCode(String receiptCode);

    boolean existsByReceiptCode(String receiptCode);

    /**
     * ¿Hay una cita activa (según los estados indicados) exactamente en ese
     * horario?
     */
    boolean existsByScheduledAtAndStatus_NameIn(LocalDateTime scheduledAt, Collection<String> statusNames);

    /**
     * Igual que la anterior pero ignorando una cita (para confirmar/reagendar la
     * misma cita).
     */
    boolean existsByScheduledAtAndStatus_NameInAndIdAppointmentNot(
            LocalDateTime scheduledAt, Collection<String> statusNames, String idAppointment);

    /**
     * Citas activas dentro de un rango (para calcular la disponibilidad de un día).
     */
    List<Appointment> findByScheduledAtBetweenAndStatus_NameIn(
            LocalDateTime from, LocalDateTime to, Collection<String> statusNames);
}
