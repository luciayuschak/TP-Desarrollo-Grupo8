package dao;

import domain.Competencia;
import java.util.List;

public interface CompetenciaDAO {
    List<String> listarNombresConFactoresActivos();
    List<Competencia> listarActivas();
}
