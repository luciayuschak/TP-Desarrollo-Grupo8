package domain;

abstract class EstadoCuestionarioCerrado extends EstadoCuestionario {
    @Override
    final boolean estaFinalizado() { return true; }
}
