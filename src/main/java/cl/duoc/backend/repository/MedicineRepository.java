package cl.duoc.backend.repository;

import cl.duoc.backend.entity.Medicine;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MedicineRepository extends JpaRepository<Medicine, String> {

    @Query("SELECT m FROM Medicine m WHERE m.active = true AND m.stock <= :threshold ORDER BY m.stock ASC, m.name ASC")
    List<Medicine> findCritical(@Param("threshold") int threshold);
}
