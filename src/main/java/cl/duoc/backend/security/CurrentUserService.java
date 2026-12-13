package cl.duoc.backend.security;

import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Acceso al usuario autenticado a partir del JWT. El id sale SIEMPRE del token (claim "sub"),
 * nunca del cuerpo de la petición, para que un cliente no pueda hacerse pasar por otro dueño.
 */
@Component
public class CurrentUserService {

    public static final String ADMIN = "ADMIN";
    public static final String RECEPCIONISTA = "RECEPCIONISTA";
    public static final String VETERINARIO = "VETERINARIO";
    public static final String CLIENTE = "CLIENTE";

    /** Personal de la clínica: ve datos de todos los dueños según su permiso. */
    private static final Set<String> STAFF = Set.of(ADMIN, RECEPCIONISTA, VETERINARIO);
    /** Personal clínico: accede a fichas, atenciones y vacunas. */
    private static final Set<String> CLINICAL = Set.of(ADMIN, VETERINARIO);

    public String id() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Autenticación requerida");
        }
        return auth.getName();
    }

    public boolean hasRole(String role) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }

    public boolean isStaff() {
        return STAFF.stream().anyMatch(this::hasRole);
    }

    public boolean isClinical() {
        return CLINICAL.stream().anyMatch(this::hasRole);
    }

    /** Pasa si el usuario es personal de la clínica o es el dueño indicado; si no, 403. */
    public void requireOwnerOrStaff(String ownerId) {
        if (isStaff()) {
            return;
        }
        if (ownerId == null || !ownerId.equals(id())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No tienes permiso para acceder a datos de otro dueño");
        }
    }

    /** Pasa si el usuario es personal clínico o es el dueño indicado; si no, 403. */
    public void requireOwnerOrClinical(String ownerId) {
        if (isClinical()) {
            return;
        }
        if (ownerId == null || !ownerId.equals(id())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No tienes permiso para acceder a datos de otro dueño");
        }
    }
}
