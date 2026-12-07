package dao;

import domain.Competencia;
import java.util.List;
import java.util.Optional;

public interface CompetenciaDAO {
    List<String> listarNombresConFactoresActivos();
    List<Competencia> listarActivas();
    Optional<Competencia> buscarActivaPorId(Long id);
    boolean existeCodigoCompetencia(Long codigo);
    boolean existeNombreCompetencia(String nombre);
    void guardarCompetencia(Competencia competencia);
}
