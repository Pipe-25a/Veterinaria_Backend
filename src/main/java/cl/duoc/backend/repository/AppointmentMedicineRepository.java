package cl.duoc.backend.repository;

import cl.duoc.backend.entity.AppointmentMedicine;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppointmentMedicineRepository extends JpaRepository<AppointmentMedicine, String> {

    List<AppointmentMedicine> findByAppointment_Pet_Owner_IdUser(String ownerId);
}
