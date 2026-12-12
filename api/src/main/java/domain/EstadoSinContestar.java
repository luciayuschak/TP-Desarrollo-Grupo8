package domain;

public final class EstadoSinContestar extends EstadoCuestionarioCerrado {
    @Override
    public Enum_estado_cuestionario codigo() { return Enum_estado_cuestionario.SIN_CONTESTAR; }
}
