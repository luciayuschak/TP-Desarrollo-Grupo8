package documentos;

public interface Documento_generable<D, T> {
    Documento<T> generar(D datos);
}
