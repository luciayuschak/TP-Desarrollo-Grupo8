package gestores;

import domain.CantidadPorEstadoEvaluacion;
import domain.Enum_estado_cuestionario;
import domain.MaximoPreguntaCuestionario;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

final class CalculadorMerito {
    private CalculadorMerito() {}

    static Map<Integer, Integer> contarEvaluacionesCompletas(List<CantidadPorEstadoEvaluacion> filas) {
        var porEvaluacion = filas.stream().collect(Collectors.groupingBy(CantidadPorEstadoEvaluacion::idEvaluacion));
        Map<Integer, Integer> resultado = new HashMap<>();
        for (var estados : porEvaluacion.values()) {
            if (estados.stream().allMatch(e -> e.estado() == Enum_estado_cuestionario.COMPLETO)
                    && estados.stream().mapToInt(CantidadPorEstadoEvaluacion::cantidad).sum() > 0) {
                resultado.merge(estados.getFirst().codigoPuesto(), 1, Integer::sum);
            }
        }
        return resultado;
    }

    static Map<Long, Map<Long, Double>> maximosPorCompetencia(List<MaximoPreguntaCuestionario> filas) {
        record CompetenciaCuestionario(Long cuestionario, Long competencia) {}
        var porCompetencia = new HashMap<CompetenciaCuestionario, List<MaximoPreguntaCuestionario>>();
        for (var fila : filas) {
            if (fila.idCompetencia() != null)
                porCompetencia.computeIfAbsent(new CompetenciaCuestionario(fila.idCuestionario(), fila.idCompetencia()),
                        k -> new ArrayList<>()).add(fila);
        }
        Map<Long, Map<Long, Double>> resultado = new HashMap<>();
        for (var entrada : porCompetencia.entrySet()) {
            var preguntas = entrada.getValue();
            if (preguntas.stream().anyMatch(p -> p.idFactor() == null || p.maximo() == null)) continue;
            var factores = preguntas.stream().collect(Collectors.groupingBy(MaximoPreguntaCuestionario::idFactor));
            if (factores.values().stream().anyMatch(f -> f.size() != 2)) continue;
            var suma = preguntas.stream().map(MaximoPreguntaCuestionario::maximo).reduce(BigDecimal.ZERO, BigDecimal::add);
            double maximo = suma.divide(BigDecimal.valueOf(2L * factores.size()), 2, RoundingMode.HALF_UP).doubleValue();
            var clave = entrada.getKey();
            resultado.computeIfAbsent(clave.cuestionario(), k -> new HashMap<>()).put(clave.competencia(), maximo);
        }
        return resultado;
    }
}
