package cl.duoc.backend.repository;

import cl.duoc.backend.dto.AttentionByPeriodDto;
import cl.duoc.backend.dto.AttentionByStatusDto;
import cl.duoc.backend.entity.Attention;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AttentionRepository extends JpaRepository<Attention, String> {

    List<Attention> findByPet_IdPetOrderByCreatedAtDesc(String petId);

    List<Attention> findByPet_Owner_IdUserOrderByCreatedAtDesc(String ownerId);

    @Query("""
            SELECT new cl.duoc.backend.dto.AttentionByPeriodDto(
                a.idAttention,
                ap.idAppointment,
                p.name,
                a.diagnosis,
                a.treatment,
                a.observations,
                a.createdAt,
                s.name
            )
            FROM Attention a
            LEFT JOIN a.appointment ap
            LEFT JOIN ap.status s
            LEFT JOIN a.pet p
            WHERE a.createdAt >= :start AND a.createdAt < :endExclusive
            ORDER BY a.createdAt ASC
            """)
    List<AttentionByPeriodDto> findAttentionsByPeriod(
            @Param("start") LocalDateTime start,
            @Param("endExclusive") LocalDateTime endExclusive);

    @Query("""
            SELECT new cl.duoc.backend.dto.AttentionByStatusDto(
                COALESCE(s.name, 'SIN_ESTADO'),
                COUNT(a)
            )
            FROM Attention a
            LEFT JOIN a.appointment ap
            LEFT JOIN ap.status s
            GROUP BY s.name
            ORDER BY s.name ASC
            """)
    List<AttentionByStatusDto> countAttentionsByStatus();
}
