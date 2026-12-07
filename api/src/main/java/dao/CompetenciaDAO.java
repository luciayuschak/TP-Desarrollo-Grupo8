package dao;

import domain.Competencia;
import java.util.List;

public interface CompetenciaDAO {
    List<String> listarNombresConFactoresActivos();
    List<Competencia> listarActivas();
    boolean existeCodigoCompetencia(Long codigo);
    boolean existeNombreCompetencia(String nombre);
    void guardarCompetencia(Competencia competencia);
}
