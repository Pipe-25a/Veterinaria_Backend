package cl.duoc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "attentions")
@Getter
@Setter
@NoArgsConstructor
public class Attention {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String idAttention;

    @ManyToOne
    @JoinColumn(name = "appointment_id")
    private Appointment appointment;

    /** Mascota atendida. Se deduce de la cita si no se indica. */
    @ManyToOne
    @JoinColumn(name = "pet_id")
    private Pet pet;

    /** Profesional que registró la atención (sale del token). */
    @ManyToOne
    @JoinColumn(name = "registered_by")
    private User registeredBy;

    private String diagnosis;

    private String treatment;

    private String observations;

    /** Fecha sugerida para el próximo control. */
    private LocalDate nextCheckup;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
