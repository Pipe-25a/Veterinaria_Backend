package cl.duoc.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos del formulario de contacto público. */
public record ContactRequestDto(
        @NotBlank(message = "El nombre es obligatorio") @Size(max = 100, message = "El nombre no puede superar 100 caracteres") String name,
        @NotBlank(message = "El correo es obligatorio") @Email(message = "El correo no es válido") @Size(max = 150, message = "El correo no puede superar 150 caracteres") String email,
        @Size(max = 30, message = "El teléfono no puede superar 30 caracteres") String phone,
        @Size(max = 150, message = "El asunto no puede superar 150 caracteres") String subject,
        @NotBlank(message = "El mensaje es obligatorio") @Size(max = 2000, message = "El mensaje no puede superar 2000 caracteres") String message) {
}
