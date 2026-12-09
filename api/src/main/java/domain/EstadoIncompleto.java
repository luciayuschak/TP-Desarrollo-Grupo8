package domain;

public final class EstadoIncompleto extends EstadoCuestionario {
    @Override
    public Enum_estado_cuestionario codigo() { return Enum_estado_cuestionario.INCOMPLETO; }
}
