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
    Enum_estado_cuestionario estadoAlVencer() { return Enum_estado_cuestionario.INCOMPLETO; }

    @Override
    void cerrar(Cuestionario q, Enum_estado_cuestionario destino, LocalDateTime fecha) {
        if (destino == Enum_estado_cuestionario.COMPLETO || destino == Enum_estado_cuestionario.INCOMPLETO)
            q.marcarCierre(EstadoCuestionario.desde(destino), fecha);
        else super.cerrar(q, destino, fecha);
    }
}
