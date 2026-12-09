package gestores.cuestionarios;

import domain.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CalculadorResultadosTest {
    private Bloque_cuestionario bloque(long id, Factor factor, double... puntajes) {
        var b = new Bloque_cuestionario(id, (int) id, puntajes.length, false);
        for (int i = 0; i < puntajes.length; i++) {
            var p = new Pregunta(id * 10 + i, "P", "Pregunta", factor);
            var pregunta = new Pregunta_por_cuestionario(id * 10 + i, b, p, i + 1, false);
            pregunta.responder(new Item_respuesta(1L, 1, "SI"), puntajes[i]);
            b.agregarPreguntaPersistida(pregunta);
        }
        b.marcarCompleto();
        return b;
    }

    @Test
    void promediaFactoresPorCompetenciaSinMezclarlas() {
        var c1 = new Competencia(1L, "JAVA");
        var c2 = new Competencia(2L, "EQUIPO");
        var q = new Cuestionario(1L);
        var resultados = CalculadorResultados.calcular(q, List.of(
                bloque(1L, new Factor(1L, "F1", c1), 8, 10),
                bloque(2L, new Factor(2L, "F2", c1), 6, 8),
                bloque(3L, new Factor(3L, "F3", c2), 2, 3)));
        assertEquals(2, resultados.size());
        assertEquals(8d, resultados.getFirst().getPuntaje_obtenido());
        assertEquals(2.5d, resultados.getLast().getPuntaje_obtenido());
    }

    @Test
    void rechazaFactoresIncompletosYCuestionariosVacios() {
        var f = new Factor(1L, "F", new Competencia(1L, "JAVA"));
        var q = new Cuestionario(1L);
        assertThrows(IllegalStateException.class, () -> CalculadorResultados.calcular(q, List.of(bloque(1L, f, 8))));
        assertThrows(IllegalStateException.class, () -> CalculadorResultados.calcular(q, List.of()));
    }

    @Test
    void conservaRedondeoDeDosDecimales() {
        var f = new Factor(1L, "F", new Competencia(1L, "JAVA"));
        assertEquals(1.01d, CalculadorResultados.calcular(new Cuestionario(1L),
                List.of(bloque(1L, f, 1.00, 1.01))).getFirst().getPuntaje_obtenido());
    }
}
