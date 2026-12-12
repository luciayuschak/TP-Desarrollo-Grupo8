package domain;

public final class EstadoIncompleto extends EstadoCuestionarioCerrado {
    @Override
    public Enum_estado_cuestionario codigo() { return Enum_estado_cuestionario.INCOMPLETO; }
}
