package cl.duoc.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class VeterinaryServiceDto {
    private String idService;

    @NotBlank(message = "El nombre del servicio es obligatorio")
    @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
    private String name;

    @Size(max = 500, message = "La descripción no puede superar 500 caracteres")
    private String description;

    // 👇 AGREGAMOS EL PRECIO
    private BigDecimal price;

    private String categoryId;

    // 👇 AGREGAMOS EL NOMBRE DE LA CATEGORÍA (Para que el frontend lo muestre)
    private String categoryName;

    private Boolean available;

    private Boolean featured;
}