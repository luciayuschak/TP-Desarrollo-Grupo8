package domain;

import java.time.LocalDateTime;

public final class EstadoActivo extends EstadoCuestionarioAbierto {
    @Override
    public Enum_estado_cuestionario codigo() { return Enum_estado_cuestionario.ACTIVO; }

    @Override
    boolean puedeIniciar() { return true; }

    @Override
    LocalDateTime fechaLimite(Cuestionario q) {
        if (q.getFecha_activacion() == null)
            throw new IllegalStateException("El cuestionario no tiene fecha de activación.");
        return q.getFecha_activacion().plusSeconds(q.getTiempo_max_activo_segundos());
    }

    @Override
    EstadoCuestionario estadoAlVencer() { return new EstadoSinContestar(); }

    @Override
    void iniciar(Cuestionario q, LocalDateTime fecha) {
        if (!verificarVencimiento(q, fecha)) q.marcarInicio(new EstadoEnProceso(), fecha);
    }

}
