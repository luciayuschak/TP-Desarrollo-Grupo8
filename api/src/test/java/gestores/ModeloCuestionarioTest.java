package gestores;

import domain.Competencia;
import domain.Factor;
import domain.Item_respuesta;
import domain.Ponderacion_respuesta;
import domain.Pregunta;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ModeloCuestionarioTest {
    private final Competencia java = new Competencia(1L, "Java") {};
    private final Competencia equipo = new Competencia(2L, "Equipo") {};

    private Pregunta pregunta(long id, Factor factor, double peso) {
        Pregunta p = new Pregunta(id, "P" + id, "Texto " + id, factor);
        p.agregarPonderacion(new Ponderacion_respuesta(new Item_respuesta(1L, 1, "A"), peso));
        p.agregarPonderacion(new Ponderacion_respuesta(new Item_respuesta(2L, 2, "B"), 10 - peso));
        return p;
    }
    private static Map<Long, BigDecimal> maximosPorFactor(List<Pregunta> preguntas) {
        return preguntas.stream().collect(Collectors.groupingBy(p -> p.getFactor().getId_factor(),
                Collectors.reducing(BigDecimal.ZERO, p -> p.getPonderacionRespuestas().stream()
                        .map(o -> BigDecimal.valueOf(o.getPonderacion()))
                        .max(BigDecimal::compareTo).orElseThrow(), BigDecimal::add)));
    }

    @Test
    void sorteaParejasDistintasConMismosFactoresYMaximos() {
        var sintaxis = new Factor(10L, "Sintaxis", java);
        var objetos = new Factor(11L, "Objetos", java);
        var comunicacion = new Factor(20L, "Comunicacion", equipo);
        var incompleto = new Factor(21L, "Factor sin preguntas suficientes", equipo);
        var banco = List.of(pregunta(1, sintaxis, 10), pregunta(2, sintaxis, 6),
                pregunta(3, sintaxis, 9), pregunta(4, sintaxis, 7),
                pregunta(5, objetos, 8), pregunta(6, objetos, 8), pregunta(7, objetos, 5),
                pregunta(8, comunicacion, 7.25), pregunta(9, comunicacion, 7.25),
                pregunta(10, incompleto, 10));
        var random = new Random(25);
        var modelo = new ModeloCuestionario(banco, random);
        var primero = modelo.sortear(random);
        var maximos = maximosPorFactor(primero);
        var combinaciones = new HashSet<List<Long>>();
        for (int i = 0; i < 100; i++) {
            var preguntas = modelo.sortear(random);
            assertEquals(6, preguntas.size());
            assertEquals(6L, preguntas.stream().map(Pregunta::getId_pregunta).distinct().count());
            assertEquals(Map.of(10L, 2L, 11L, 2L, 20L, 2L), preguntas.stream().collect(
                    Collectors.groupingBy(p -> p.getFactor().getId_factor(), Collectors.counting())));
            assertEquals(maximos, maximosPorFactor(preguntas));
            combinaciones.add(preguntas.stream().map(Pregunta::getId_pregunta).sorted().toList());
        }
        assertTrue(combinaciones.size() > 1);

        assertEquals(new BigDecimal("14.50"), modelo.puntajeMaximo());
    }

    @Test
    void unicoParSePuedeRepetirSinInventarPreguntas() {
        var factor = new Factor(10L, "Sintaxis", java);
        var banco = List.of(pregunta(1, factor, 8), pregunta(2, factor, 7));
        var modelo = new ModeloCuestionario(banco, new Random(1));
        assertEquals(new BigDecimal("7.50"), modelo.puntajeMaximo());
        for (int i = 0; i < 10; i++) assertEquals(List.of(1L, 2L), modelo.sortear(new Random(i))
                .stream().map(Pregunta::getId_pregunta).sorted().toList());
    }

    @Test
    void rechazaBancoSinPares() {
        var factor = new Factor(10L, "Sintaxis", java);
        assertThrows(IllegalStateException.class, () -> new ModeloCuestionario(
                List.of(pregunta(1, factor, 8)), new Random(1)));
    }
}
