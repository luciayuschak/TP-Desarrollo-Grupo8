package dao;

import domain.Evaluacion;
import java.util.List;
import java.util.Map;

public interface EvaluacionDAO {
    List<Evaluacion> buscarPorPuesto(Integer codigoPuesto);
    List<Evaluacion> buscarEvaluacionesConCandidatos(Integer codigoPuesto, List<Long> idsEvaluacion);
    Map<Integer, Integer> contarEvaluacionesCompletas(List<Integer> codigos);
    void guardar(Evaluacion evaluacion);
}
