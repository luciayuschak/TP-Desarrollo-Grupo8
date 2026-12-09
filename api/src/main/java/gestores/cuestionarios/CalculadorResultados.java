package gestores.cuestionarios;

import domain.Bloque_cuestionario;
import domain.Competencia;
import domain.Cuestionario;
import domain.Factor;
import domain.Pregunta_por_cuestionario;
import domain.Resultado_por_competencia;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CalculadorResultados {
    private CalculadorResultados() {}

    public static List<Resultado_por_competencia> calcular(Cuestionario q,
                                                                  List<Bloque_cuestionario> bloques) {

        Map<Long, List<Pregunta_por_cuestionario>> porFactor = new LinkedHashMap<>();
        Map<Long, Competencia> competencias = new LinkedHashMap<>();
        for (var bloque : bloques) for (var pregunta : bloque.getPreguntas()) {
            Factor factor = pregunta.getPregunta().getFactor();
            competencias.put(factor.getCompetencia().getId_competencia(), factor.getCompetencia());
            porFactor.computeIfAbsent(factor.getId_factor(), k -> new ArrayList<>()).add(pregunta);
        }
        Map<Long, List<BigDecimal>> totalesPorCompetencia = new LinkedHashMap<>();
        for (var preguntas : porFactor.values()) {
            if (preguntas.size() != 2 || preguntas.stream().anyMatch(p -> !p.isCompleta()
                    || p.getPonderacion_obtenida() == null))
                throw new IllegalStateException("No se pueden calcular resultados: hay un factor incompleto.");
            BigDecimal suma = preguntas.stream().map(p -> BigDecimal.valueOf(p.getPonderacion_obtenida()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            Long idCompetencia = preguntas.getFirst().getPregunta().getFactor().getCompetencia().getId_competencia();
            totalesPorCompetencia.computeIfAbsent(idCompetencia, k -> new ArrayList<>())
                    .add(suma.divide(BigDecimal.valueOf(2), 8, RoundingMode.HALF_UP));
        }
        if (totalesPorCompetencia.isEmpty())
            throw new IllegalStateException("El cuestionario no tiene factores evaluables.");
        List<Resultado_por_competencia> resultados = new ArrayList<>();
        for (var entrada : totalesPorCompetencia.entrySet()) {
            BigDecimal suma = entrada.getValue().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal promedio = suma.divide(BigDecimal.valueOf(entrada.getValue().size()),
                    2, RoundingMode.HALF_UP);
            resultados.add(new Resultado_por_competencia(q, competencias.get(entrada.getKey()), promedio.doubleValue()));
        }
        return resultados;
    }
}
