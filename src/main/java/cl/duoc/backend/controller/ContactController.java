package cl.duoc.backend.controller;

import cl.duoc.backend.dto.ApiErrorDto;
import cl.duoc.backend.dto.ContactRequestDto;
import cl.duoc.backend.entity.ContactMessage;
import cl.duoc.backend.repository.ContactMessageRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Contact", description = "Formulario de contacto público (no requiere sesión).")
@RestController
@RequestMapping("/api/v1/contact")
@RequiredArgsConstructor
public class ContactController {

    private static final Logger log = LoggerFactory.getLogger(ContactController.class);

    private final ContactMessageRepository contactMessageRepository;

    @Operation(summary = "Enviar mensaje de contacto", description = "Guarda el mensaje para que la clínica lo revise. Endpoint público.")
    @SecurityRequirements()
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Mensaje recibido"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    @PostMapping
    public ResponseEntity<Map<String, String>> send(@Valid @RequestBody ContactRequestDto request) {
        ContactMessage entity = new ContactMessage();
        entity.setName(request.name().trim());
        entity.setEmail(request.email().trim());
        entity.setPhone(request.phone() == null || request.phone().isBlank() ? null : request.phone().trim());
        entity.setSubject(request.subject() == null || request.subject().isBlank() ? null : request.subject().trim());
        entity.setMessage(request.message().trim());
        ContactMessage saved = contactMessageRepository.save(entity);
        log.info("Mensaje de contacto recibido: {}", saved.getIdContactMessage());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("id", saved.getIdContactMessage(), "message", "Mensaje recibido. Te contactaremos pronto."));
    }
}
