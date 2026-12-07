package importacion;

import java.util.UUID;

public final class ControlImportacion {
    private enum Estado { PREPARADA, EN_CURSO, CANCELADA, FINALIZANDO, TERMINADA }
    private final String id = UUID.randomUUID().toString();
    private Estado estado = Estado.PREPARADA;

    public String getId() { return id; }

    public synchronized void iniciar() {
        comprobar();
        if (estado != Estado.PREPARADA) throw new IllegalArgumentException("La importación ya fue iniciada.");
        estado = Estado.EN_CURSO;
    }

    public synchronized boolean cancelar() {
        if (estado == Estado.CANCELADA) return true;
        if (estado != Estado.PREPARADA && estado != Estado.EN_CURSO) return false;
        estado = Estado.CANCELADA;
        return true;
    }

    public synchronized void comprobar() {
        if (estado == Estado.CANCELADA) throw new IllegalArgumentException("Importación cancelada.");
    }

    public synchronized void finalizar() {
        comprobar();
        if (estado != Estado.EN_CURSO) throw new IllegalStateException("La importación no está en curso.");
        estado = Estado.FINALIZANDO;
    }

    public synchronized void terminar() {
        if (estado != Estado.CANCELADA) estado = Estado.TERMINADA;
    }

    public synchronized boolean permiteNueva() {
        return estado == Estado.PREPARADA || estado == Estado.CANCELADA || estado == Estado.TERMINADA;
    }
}
