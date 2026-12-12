package domain;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

abstract class EstadoCuestionarioAbierto extends EstadoCuestionario {
    abstract LocalDateTime fechaLimite(Cuestionario q);
    abstract EstadoCuestionario estadoAlVencer();

    @Override
    boolean admiteAccesos() { return true; }

    @Override
    boolean verificarVencimiento(Cuestionario q, LocalDateTime ahora) {
        if (!ahora.isAfter(fechaLimite(q))) return false;
        q.marcarCierre(estadoAlVencer(), ahora);
        return true;
    }

    @Override
    Long tiempoRestante(Cuestionario q, LocalDateTime ahora) {
        return Math.max(0L, ChronoUnit.SECONDS.between(ahora, fechaLimite(q)));
    }

    @Override
    void registrarAcceso(Cuestionario q, LocalDateTime fecha) {
        if (verificarVencimiento(q, fecha)) return;
        if (q.getCantidad_accesos() >= q.getCantidad_accesos_max()) {
            q.marcarCierre(new EstadoIncompleto(), fecha);
            return;
        }
        q.anotarAcceso(fecha);
    }
}
