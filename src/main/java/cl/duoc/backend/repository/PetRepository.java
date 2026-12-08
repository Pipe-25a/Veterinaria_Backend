package cl.duoc.backend.repository;

import cl.duoc.backend.entity.Pet;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PetRepository extends JpaRepository<Pet, String> {

    List<Pet> findByOwner_IdUser(String ownerId);
}
