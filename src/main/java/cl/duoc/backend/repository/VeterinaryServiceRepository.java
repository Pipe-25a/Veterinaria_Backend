package cl.duoc.backend.repository;

import cl.duoc.backend.entity.VeterinaryService;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface VeterinaryServiceRepository extends JpaRepository<VeterinaryService, String> {

    Optional<VeterinaryService> findByName(String name);

    @Query("SELECT s FROM VeterinaryService s WHERE s.available = false ORDER BY s.name ASC")
    List<VeterinaryService> findUnavailable();
}
