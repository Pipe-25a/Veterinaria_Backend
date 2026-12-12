package cl.duoc.backend.repository;

import cl.duoc.backend.entity.Vaccination;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VaccinationRepository extends JpaRepository<Vaccination, String> {

    List<Vaccination> findByPet_IdPetOrderByAppliedAtDesc(String petId);

    List<Vaccination> findByPet_Owner_IdUserOrderByAppliedAtDesc(String ownerId);

    @Query("SELECT v FROM Vaccination v WHERE v.expiresAt BETWEEN :from AND :to ORDER BY v.expiresAt ASC")
    List<Vaccination> findUpcoming(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("SELECT v FROM Vaccination v WHERE v.pet.owner.idUser = :ownerId AND v.expiresAt BETWEEN :from AND :to ORDER BY v.expiresAt ASC")
    List<Vaccination> findUpcomingByOwnerId(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            @Param("ownerId") String ownerId);
}
