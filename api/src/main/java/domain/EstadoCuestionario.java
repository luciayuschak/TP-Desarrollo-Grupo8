package domain;

import java.time.LocalDateTime;

public abstract class EstadoCuestionario {
    public abstract Enum_estado_cuestionario codigo();

    static EstadoCuestionario desde(Enum_estado_cuestionario codigo) {
        return switch (codigo) {
            case ACTIVO -> new EstadoActivo();
            case EN_PROCESO -> new EstadoEnProceso();
            case COMPLETO -> new EstadoCompleto();
            case INCOMPLETO -> new EstadoIncompleto();
            case SIN_CONTESTAR -> new EstadoSinContestar();
        };
    }

    boolean admiteAccesos() { return false; }
    boolean puedeIniciar() { return false; }
    boolean puedeResponder() { return false; }
    boolean verificarVencimiento(Cuestionario q, LocalDateTime ahora) { return false; }
    Long tiempoRestante(Cuestionario q, LocalDateTime ahora) { return null; }

    void registrarAcceso(Cuestionario q, LocalDateTime fecha) {
        throw new IllegalStateException("El cuestionario ya no admite accesos.");
    }

    void iniciar(Cuestionario q, LocalDateTime fecha) {
        throw new IllegalStateException("El cuestionario no puede iniciarse.");
    }

    void cerrar(Cuestionario q, Enum_estado_cuestionario destino, LocalDateTime fecha) {
        throw new IllegalStateException("Transición de estado no permitida.");
    }
}
