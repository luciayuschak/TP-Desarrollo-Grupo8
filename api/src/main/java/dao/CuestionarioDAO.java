package dao;

import domain.Cuestionario;

public interface CuestionarioDAO {
    Cuestionario buscarPorDocumento(String tipoDocumento, String documento);
    Cuestionario buscarPorId(long idCuestionario);
    void actualizar(Cuestionario cuestionario);
    long guardar(Cuestionario cuestionario);
}
