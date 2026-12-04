package gestores;

import domain.CantidadPorEstadoEvaluacion;
import domain.Enum_estado_cuestionario;
import domain.MaximoPreguntaCuestionario;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CalculadorMeritoTest {
    @Test
    void unaEvaluacionCompletaRequiereTodosLosCuestionariosCompletos() {
        assertEquals(Map.of(1, 1), CalculadorMerito.contarEvaluacionesCompletas(List.of(
                new CantidadPorEstadoEvaluacion(1, 1L, Enum_estado_cuestionario.COMPLETO, 3),
                new CantidadPorEstadoEvaluacion(1, 2L, Enum_estado_cuestionario.COMPLETO, 2),
                new CantidadPorEstadoEvaluacion(1, 2L, Enum_estado_cuestionario.EN_PROCESO, 1),
                new CantidadPorEstadoEvaluacion(2, 3L, null, 1))));
    }
    private static MaximoPreguntaCuestionario fila(long competencia, Long factor, long pregunta, String valor) {
        return new MaximoPreguntaCuestionario(1L, competencia, factor, pregunta,
                valor == null ? null : new BigDecimal(valor));
    }
    @Test
    void promediaFactoresDeDosPreguntasYOmiteCompetenciasInvalidas() {
        assertEquals(Map.of(1L, Map.of(10L, 8.13)), CalculadorMerito.maximosPorCompetencia(List.of(
                fila(10L, 1L, 1L, "8.50"), fila(10L, 1L, 2L, "8.00"),
                fila(10L, 2L, 3L, "8.00"), fila(10L, 2L, 4L, "8.00"),
                fila(20L, 3L, 5L, "8"),
                fila(30L, 4L, 6L, "8"), fila(30L, 4L, 7L, null),
                fila(40L, null, 8L, "9"), fila(40L, null, 9L, "9"))));
    }
}
