package cl.duoc.backend.repository;

import cl.duoc.backend.entity.Vaccination;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VaccinationRepository extends JpaRepository<Vaccination, String> {

    List<Vaccination> findByPet_IdPetOrderByAppliedAtDesc(String petId);

    List<Vaccination> findByPet_Owner_IdUserOrderByAppliedAtDesc(String ownerId);
}
