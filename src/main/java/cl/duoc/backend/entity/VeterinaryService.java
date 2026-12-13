package cl.duoc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal; 

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "services")
@Getter
@Setter
@NoArgsConstructor
public class VeterinaryService {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String idService;

    @Column(nullable = false)
    private String name;

    private String description;

    // 👇 AGREGA ESTO
    @Column(nullable = false)
    private BigDecimal price;

    @ManyToOne(fetch = FetchType.EAGER) // <-- Fuerza a traer la categoría completa
    @JsonIgnoreProperties("hibernateLazyInitializer")
    @JoinColumn(name = "category_id")
    private ServiceCategory category;

    private Boolean available;

    private Boolean featured;
}