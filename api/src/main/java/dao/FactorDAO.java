package dao;

import domain.Factor;
import java.util.List;
import java.util.Optional;

public interface FactorDAO {
    List<String> listarNombresActivos(String competencia);
    List<Factor> buscarPorCompetencia(Long idCompetencia);
    Optional<Factor> buscarPorId(Long idFactor);
    List<Factor> listarActivos();
    List<Integer> listarOrdenesOcupados(Long idCompetencia);
    boolean existeCodigo(Long codigo);
    boolean existeNombre(String nombre);
    boolean existeOrden(Long idCompetencia, Integer nroOrden);
    void guardar(Factor factor);
}
