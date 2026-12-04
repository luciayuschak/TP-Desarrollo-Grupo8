package dao;

import domain.Bloque_cuestionario;
import domain.Pregunta_por_cuestionario;
import java.util.List;
import java.util.Map;

public interface PreguntaPorCuestionarioDAO {
    List<Pregunta_por_cuestionario> buscarPorBloques(List<Bloque_cuestionario> bloques);
    void guardar(long idBloque, Pregunta_por_cuestionario pregunta);
    Map<Long, Map<Long, Double>> buscarMaximosPorCompetencia(List<Long> idsCuestionario);
    void guardarRespuestas(Bloque_cuestionario bloque);
    void guardarBorrador(Bloque_cuestionario bloque);
}
