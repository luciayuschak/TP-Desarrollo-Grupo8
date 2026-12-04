package gestores;

import domain.Pregunta;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;



public final class ModeloCuestionario {
    private record Par(Pregunta primera, Pregunta segunda) {}
    private record FactorModelo(Long competencia, BigDecimal sumaMaxima, List<Par> pares) {}
    private final List<FactorModelo> factores;

    public ModeloCuestionario(List<Pregunta> disponibles, Random aleatorio) {
        Map<Long, Map<Long, Pregunta>> agrupadas = new LinkedHashMap<>();
        for (Pregunta p : disponibles)
            agrupadas.computeIfAbsent(p.getFactor().getId_factor(), id -> new LinkedHashMap<>())
                    .putIfAbsent(p.getId_pregunta(), p);
        var modelos = new ArrayList<FactorModelo>();
        for (var grupo : agrupadas.values()) {
            var preguntas = List.copyOf(grupo.values());
            if (preguntas.size() < 2) continue;
            var maximos = preguntas.stream().map(ModeloCuestionario::maximoPregunta).toList();
            Map<BigDecimal, List<Par>> porMaximo = new TreeMap<>();
            for (int i = 0; i < preguntas.size(); i++) {
                for (int k = i + 1; k < preguntas.size(); k++) {
                    var suma = maximos.get(i).add(maximos.get(k));
                    porMaximo.computeIfAbsent(suma, x -> new ArrayList<>())
                            .add(new Par(preguntas.get(i), preguntas.get(k)));
                }
            }

            int variedad = porMaximo.values().stream().mapToInt(List::size).max().orElseThrow();
            var alternativas = porMaximo.entrySet().stream()
                    .filter(e -> e.getValue().size() == variedad).toList();
            var elegida = alternativas.get(aleatorio.nextInt(alternativas.size()));
            modelos.add(new FactorModelo(preguntas.getFirst().getFactor().getCompetencia().getId_competencia(),
                    elegida.getKey(), List.copyOf(elegida.getValue())));
        }
        if (modelos.isEmpty()) throw new IllegalStateException("No hay preguntas suficientes.");
        factores = List.copyOf(modelos);
    }

    public List<Pregunta> sortear(Random aleatorio) {
        var elegidas = new ArrayList<Pregunta>();
        for (var factor : factores) {
            var par = factor.pares().get(aleatorio.nextInt(factor.pares().size()));
            elegidas.add(par.primera());
            elegidas.add(par.segunda());
        }
        Collections.shuffle(elegidas, aleatorio);
        return elegidas;
    }

    public BigDecimal puntajeMaximo() {
        Map<Long, List<BigDecimal>> porCompetencia = new LinkedHashMap<>();
        for (var factor : factores)
            porCompetencia.computeIfAbsent(factor.competencia(), x -> new ArrayList<>())
                    .add(factor.sumaMaxima());


        return porCompetencia.values().stream().map(sumas -> sumas.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(2L * sumas.size()), 2, RoundingMode.HALF_UP))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal maximoPregunta(Pregunta pregunta) {
        return pregunta.getPonderacionRespuestas().stream()
                .map(p -> BigDecimal.valueOf(p.getPonderacion()))
                .max(BigDecimal::compareTo)
                .orElseThrow(() -> new IllegalStateException("Hay una pregunta sin ponderaciones."));
    }
}
