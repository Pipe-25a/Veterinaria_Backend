package cl.duoc.backend.repository;

import cl.duoc.backend.dto.NewPatientReportDto;
import cl.duoc.backend.entity.Pet;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PetRepository extends JpaRepository<Pet, String> {

    List<Pet> findByOwner_IdUser(String ownerId);

    @Query("""
            SELECT new cl.duoc.backend.dto.NewPatientReportDto(
                p.idPet,
                p.name,
                p.species,
                p.breed,
                MIN(a.scheduledAt)
            )
            FROM Appointment a
            JOIN a.pet p
            GROUP BY p.idPet, p.name, p.species, p.breed
            HAVING MIN(a.scheduledAt) >= :start AND MIN(a.scheduledAt) < :endExclusive
            ORDER BY MIN(a.scheduledAt) ASC
            """)
    List<NewPatientReportDto> findNewPatientsByFirstAppointment(
            @Param("start") LocalDateTime start,
            @Param("endExclusive") LocalDateTime endExclusive);
}
