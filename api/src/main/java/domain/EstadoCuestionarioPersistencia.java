package domain;

final class EstadoCuestionarioPersistencia {
    private EstadoCuestionarioPersistencia() {}

    static EstadoCuestionario desde(Enum_estado_cuestionario codigo) {
        return switch (codigo) {
            case ACTIVO -> new EstadoActivo();
            case EN_PROCESO -> new EstadoEnProceso();
            case COMPLETO -> new EstadoCompleto();
            case INCOMPLETO -> new EstadoIncompleto();
            case SIN_CONTESTAR -> new EstadoSinContestar();
        };
    }
}
