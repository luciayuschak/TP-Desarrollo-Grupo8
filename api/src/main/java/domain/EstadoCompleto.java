package domain;

public final class EstadoCompleto extends EstadoCuestionarioCerrado {
    @Override
    boolean estaCompleto() { return true; }

    @Override
    public Enum_estado_cuestionario codigo() { return Enum_estado_cuestionario.COMPLETO; }
}
