package cl.duoc.backend.repository;

import cl.duoc.backend.entity.Attention;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttentionRepository extends JpaRepository<Attention, String> {

    List<Attention> findByPet_IdPetOrderByCreatedAtDesc(String petId);

    List<Attention> findByPet_Owner_IdUserOrderByCreatedAtDesc(String ownerId);
}
