package excepciones;

public final class CandidatosConCuestionarioPendienteException extends IllegalStateException {
    public CandidatosConCuestionarioPendienteException(String mensaje) {
        super(mensaje);
    }
}
