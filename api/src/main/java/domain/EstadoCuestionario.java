package domain;

import java.time.LocalDateTime;

public abstract class EstadoCuestionario {
    public abstract Enum_estado_cuestionario codigo();

    boolean admiteAccesos() { return false; }
    boolean puedeIniciar() { return false; }
    boolean puedeResponder() { return false; }
    boolean estaFinalizado() { return false; }
    boolean estaCompleto() { return false; }
    boolean verificarVencimiento(Cuestionario q, LocalDateTime ahora) { return false; }
    Long tiempoRestante(Cuestionario q, LocalDateTime ahora) { return null; }

    void registrarAcceso(Cuestionario q, LocalDateTime fecha) {
        throw new IllegalStateException("El cuestionario ya no admite accesos.");
    }

    void iniciar(Cuestionario q, LocalDateTime fecha) {
        throw new IllegalStateException("El cuestionario no puede iniciarse.");
    }

    void completar(Cuestionario q, LocalDateTime fecha) {
        throw new IllegalStateException("Transición de estado no permitida.");
    }
}
