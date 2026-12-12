package cl.duoc.backend.repository;

import cl.duoc.backend.entity.Vaccination;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VaccinationRepository extends JpaRepository<Vaccination, String> {

    @Query("SELECT v FROM Vaccination v WHERE v.nextDueDate BETWEEN :from AND :to ORDER BY v.nextDueDate ASC")
    List<Vaccination> findUpcoming(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("SELECT v FROM Vaccination v WHERE v.pet.owner.idUser = :ownerId AND v.nextDueDate BETWEEN :from AND :to ORDER BY v.nextDueDate ASC")
    List<Vaccination> findUpcomingByOwnerId(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            @Param("ownerId") String ownerId);
}
