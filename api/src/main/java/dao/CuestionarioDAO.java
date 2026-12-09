package dao;

import domain.Cuestionario;
import java.util.List;

public interface CuestionarioDAO {
    Cuestionario buscarPorDocumento(String tipoDocumento, String documento);
    Cuestionario buscarPorId(long idCuestionario);
    List<Cuestionario> buscarPendientesPorCandidatos(List<Integer> numeros);
    void actualizar(Cuestionario cuestionario);
    long guardar(Cuestionario cuestionario);
}
