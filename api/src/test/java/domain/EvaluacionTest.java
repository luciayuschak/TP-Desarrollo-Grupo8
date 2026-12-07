package domain;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EvaluacionTest {
    @Test
    void fechaFinSeCalculaSoloCuandoTodosLosCuestionariosPropiosTerminan() {
        var inicio = LocalDateTime.of(2026, 12, 7, 9, 0);
        var evaluacion = new Evaluacion(1L, "SELECCIÓN", "CONVOCATORIA", inicio);
        var a = new Candidato(1, new Usuario("A", "A", "1", Enum_tipo_documento.DNI));
        var b = new Candidato(2, new Usuario("B", "B", "2", Enum_tipo_documento.DNI));
        evaluacion.agregarCandidato(a); evaluacion.agregarCandidato(b);
        var q1 = new Cuestionario(1L, Enum_estado_cuestionario.COMPLETO, inicio, inicio.plusHours(1), inicio, 1);
        q1.asociar(evaluacion, a); a.agregarCuestionario(q1);
        assertNull(evaluacion.getFecha_fin());
        var q2 = new Cuestionario(2L, Enum_estado_cuestionario.EN_PROCESO, inicio, null, inicio, 1);
        q2.asociar(evaluacion, b); b.agregarCuestionario(q2);
        assertNull(evaluacion.getFecha_fin());
        q2.cerrar(Enum_estado_cuestionario.INCOMPLETO, inicio.plusHours(2));
        assertEquals(inicio.plusHours(2), evaluacion.getFecha_fin());
        assertEquals(inicio, evaluacion.getFecha_inicio());
        assertEquals("CONVOCATORIA", evaluacion.getDescripcion());
    }
}
