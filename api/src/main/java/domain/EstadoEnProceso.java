package domain;

import java.time.LocalDateTime;

public final class EstadoEnProceso extends EstadoCuestionarioAbierto {
    @Override
    public Enum_estado_cuestionario codigo() { return Enum_estado_cuestionario.EN_PROCESO; }

    @Override
    boolean puedeResponder() { return true; }

    @Override
    LocalDateTime fechaLimite(Cuestionario q) {
        if (q.getFecha_inicio() == null)
            throw new IllegalStateException("El cuestionario en proceso no tiene fecha de inicio.");
        return q.getFecha_inicio().plusSeconds(q.getTiempo_max_segundos());
    }

    @Override
    EstadoCuestionario estadoAlVencer() { return new EstadoIncompleto(); }

    @Override
    void completar(Cuestionario q, LocalDateTime fecha) {
        q.marcarCierre(new EstadoCompleto(), fecha);
    }
}
