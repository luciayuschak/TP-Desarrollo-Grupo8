package dao;

import domain.Resultado_por_competencia;
import java.util.List;
import java.util.Map;

public interface ResultadoCompetenciaDAO {
    void guardarResultados(List<Resultado_por_competencia> resultados);
    Map<Long, List<Resultado_por_competencia>> buscarResultados(Integer codigoPuesto, List<Long> idsCuestionario);
}
