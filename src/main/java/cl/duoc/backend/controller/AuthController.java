package cl.duoc.backend.controller;

import cl.duoc.backend.dto.AuthResponseDto;
import cl.duoc.backend.dto.ApiErrorDto;
import cl.duoc.backend.dto.CurrentUserDto;
import cl.duoc.backend.dto.LoginRequestDto;
import cl.duoc.backend.dto.RegisterRequestDto;
import cl.duoc.backend.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Auth", description = "Registro, inicio de sesión y validación de sesión")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @Operation(summary = "Registrar usuario", description = "Crea un usuario con rol CLIENTE (asignado por el servidor) y devuelve un JWT. "
            + "Contraseña de 8 a 72 caracteres. No requiere token.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuario creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "409", description = "Usuario o correo ya registrado")
    })
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponseDto register(@Valid @RequestBody RegisterRequestDto request) {
        return authService.register(request);
    }

    @Operation(summary = "Iniciar sesión", description = "Autentica con usuario o correo (campo identifier) y devuelve un JWT. No requiere token.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Autenticado"),
            @ApiResponse(responseCode = "400", description = "Campos vacíos"),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas o usuario inactivo")
    })
    @PostMapping("/login")
    public AuthResponseDto login(@Valid @RequestBody LoginRequestDto request) {
        return authService.login(request);
    }

    @Operation(summary = "Consultar sesión", description = "Valida el JWT y devuelve los datos del usuario autenticado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sesión válida"),
            @ApiResponse(responseCode = "401", description = "Token inválido, vencido o cuenta inactiva", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    @GetMapping("/me")
    public CurrentUserDto currentUser(@AuthenticationPrincipal Jwt jwt) {
        return authService.currentUser(jwt.getSubject());
    }

    @Operation(summary = "Renovar token", description = "Valida el JWT vigente y emite un nuevo token para el usuario autenticado si sigue activo.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Token renovado"),
            @ApiResponse(responseCode = "401", description = "Token inválido, vencido o cuenta inactiva", content = @Content(schema = @Schema(implementation = ApiErrorDto.class)))
    })
    @PostMapping("/refresh")
    public AuthResponseDto refresh(@AuthenticationPrincipal Jwt jwt) {
        return authService.refresh(jwt.getSubject());
    }
}
