package cl.duoc.backend.exception;

/**
 * Conflicto con el estado actual del negocio (409). Ejemplo: agendar o confirmar una cita
 * en un horario que ya está ocupado, o cambiar el estado de una cita que ya fue cancelada.
 * Se distingue de {@link BusinessRuleException} (422), que es para datos que violan una regla.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
