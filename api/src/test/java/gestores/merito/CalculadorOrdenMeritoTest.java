package gestores.merito;

import domain.*;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CalculadorOrdenMeritoTest {
    private final Competencia java = new Competencia(1L, "JAVA");
    private final Competencia equipo = new Competencia(2L, "EQUIPO");

    private void agregar(Evaluacion e, int nro, long id, Enum_estado_cuestionario estado) {
        var c = new Candidato(nro, new Usuario("NOMBRE", "APELLIDO", "3000" + nro, Enum_tipo_documento.DNI));
        if (estado != null) {
            var q = new Cuestionario(id, estado, null, null, null, 1);
            q.asociar(e, c);
            c.agregarCuestionario(q);
        }
        e.agregarCandidato(c);
    }

    private List<Resultado_por_competencia> resultados(long id, double a, double b) {
        var q = new Cuestionario(id);
        return List.of(new Resultado_por_competencia(q, java, a), new Resultado_por_competencia(q, equipo, b));
    }

    @Test
    void clasificaYOrdenaPorEvaluacionMinimosYPuntaje() {
        var e = new Evaluacion(1L, "PRIMERA");
        agregar(e, 1, 11, Enum_estado_cuestionario.COMPLETO);
        agregar(e, 2, 12, Enum_estado_cuestionario.COMPLETO);
        agregar(e, 3, 13, Enum_estado_cuestionario.COMPLETO);
        agregar(e, 4, 14, Enum_estado_cuestionario.EN_PROCESO);
        var e2 = new Evaluacion(2L, "SEGUNDA");
        agregar(e2, 1, 21, Enum_estado_cuestionario.COMPLETO);
        var filas = CalculadorOrdenMerito.clasificar(List.of(e2, e), Map.of(1L, 5d, 2L, 6d),
                Map.of(11L, resultados(11, 5, 6), 12L, resultados(12, 9, 8), 13L, resultados(13, 10, 5), 21L, resultados(21, 8, 8)),
                Map.of(11L, Map.of(1L, 10d, 2L, 10d), 12L, Map.of(1L, 10d, 2L, 10d)));
        assertEquals(List.of(2, 1, 4, 3, 1), filas.stream().map(f -> f.nroCandidato()).toList());
        assertEquals("ORDEN_MERITO", filas.get(1).grupo());
        assertEquals(17d, filas.getFirst().puntajeObtenido());
        assertEquals(20d, filas.getFirst().puntajeMaximo());
        assertNull(filas.get(2).puntajeObtenido());
        assertEquals("NO_ALCANZA_MINIMOS", filas.get(3).grupo());
        assertEquals(2L, filas.getLast().idEvaluacion());
    }

    @Test
    void rechazaResultadoCompletoSinCompetenciasRequeridas() {
        var e = new Evaluacion(1L, "EVALUACION");
        agregar(e, 1, 11, Enum_estado_cuestionario.COMPLETO);
        assertThrows(IllegalStateException.class, () -> CalculadorOrdenMerito.clasificar(List.of(e), Map.of(1L, 5d), Map.of(), Map.of()));
    }

    @Test
    void mantieneEstadosYDesempataPorNumeroCandidato() {
        var e = new Evaluacion(1L, "EVALUACION");
        agregar(e, 2, 12, Enum_estado_cuestionario.COMPLETO);
        agregar(e, 1, 11, Enum_estado_cuestionario.COMPLETO);
        agregar(e, 3, 13, Enum_estado_cuestionario.INCOMPLETO);
        agregar(e, 4, 14, Enum_estado_cuestionario.ACTIVO);
        agregar(e, 5, 15, Enum_estado_cuestionario.SIN_CONTESTAR);
        agregar(e, 6, 16, null);
        var filas = CalculadorOrdenMerito.clasificar(List.of(e), Map.of(1L, 5d, 2L, 5d),
                Map.of(11L, resultados(11, 7, 7), 12L, resultados(12, 7, 7)), Map.of());
        assertEquals(List.of(1,2,3,4,5,6), filas.stream().map(f -> f.nroCandidato()).toList());
        assertEquals("SIN_CUESTIONARIO", filas.getLast().grupo());
        assertNull(filas.getFirst().puntajeMaximo());
    }
}
