package dao;

import domain.Evaluacion;
import java.util.List;
import domain.CantidadPorEstadoEvaluacion;

public interface EvaluacionDAO {
    List<Evaluacion> buscarPorPuesto(Integer codigoPuesto);
    List<Evaluacion> buscarEvaluacionesConCandidatos(Integer codigoPuesto, List<Long> idsEvaluacion);
    List<CantidadPorEstadoEvaluacion> contarCandidatosPorEstado(List<Integer> codigos);
    void guardar(Evaluacion evaluacion);
}
