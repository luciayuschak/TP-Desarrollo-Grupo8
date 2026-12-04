package dao;

import domain.Cuestionario;
import domain.Enum_estado_cuestionario;

public interface CuestionarioDAO {
    Cuestionario buscarPorDocumento(String tipoDocumento, String documento, java.util.List<Enum_estado_cuestionario> estados);
    Cuestionario buscarPorId(long idCuestionario);
    void actualizar(Cuestionario cuestionario);
    long guardar(Cuestionario cuestionario);
}
