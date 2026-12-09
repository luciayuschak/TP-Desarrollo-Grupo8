package gestores.cuestionarios;

import domain.*;
import dto.EntregaBloqueDTO;
import dto.RespuestaCuestionarioDTO;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProcesadorRespuestasTest {
    private Bloque_cuestionario bloque() {
        var bloque = new Bloque_cuestionario(1L, 1, 2, false);
        var factor = new Factor(1L, "FACTOR", new Competencia(1L, "COMPETENCIA"));
        for (long id = 1; id <= 2; id++) {
            var pregunta = new Pregunta(id, "P" + id, "Pregunta", factor);
            pregunta.agregarPonderacion(new Ponderacion_respuesta(new Item_respuesta(1L, 1, "SI"), 8d));
            pregunta.agregarPonderacion(new Ponderacion_respuesta(new Item_respuesta(2L, 2, "NO"), 2d));
            bloque.agregarPreguntaPersistida(new Pregunta_por_cuestionario(id, bloque, pregunta, (int) id, false));
        }
        return bloque;
    }

    @Test
    void completaBloqueConPonderacionesDeLasOpciones() {
        var b = bloque();
        ProcesadorRespuestas.completar(b, new EntregaBloqueDTO(1, List.of(
                new RespuestaCuestionarioDTO(1L, 1L), new RespuestaCuestionarioDTO(2L, 2L))));
        assertTrue(b.isCompleto());
        assertEquals(8d, b.getPreguntas().getFirst().getPonderacion_obtenida());
        assertEquals(2d, b.getPreguntas().getLast().getPonderacion_obtenida());
    }

    @Test
    void respuestaInvalidaNoModificaNingunaPregunta() {
        var b = bloque();
        assertThrows(IllegalArgumentException.class, () -> ProcesadorRespuestas.completar(b,
                new EntregaBloqueDTO(1, List.of(new RespuestaCuestionarioDTO(1L, 1L), new RespuestaCuestionarioDTO(2L, 999L)))));
        assertFalse(b.isCompleto());
        assertTrue(b.getPreguntas().stream().noneMatch(Pregunta_por_cuestionario::isCompleta));
        assertNull(b.getPreguntas().getFirst().getRespuesta_seleccionada());
    }

    @Test
    void borradorParcialPuedeLimpiarseSinCompletarBloque() {
        var b = bloque();
        ProcesadorRespuestas.guardarBorrador(b, new EntregaBloqueDTO(1, List.of(new RespuestaCuestionarioDTO(1L, 2L))));
        assertEquals(2L, b.getPreguntas().getFirst().getRespuesta_seleccionada().getId_item_respuesta());
        assertFalse(b.isCompleto());
        ProcesadorRespuestas.guardarBorrador(b, new EntregaBloqueDTO(1, List.of()));
        assertNull(b.getPreguntas().getFirst().getRespuesta_seleccionada());
    }

    @Test
    void borradorInvalidoConservaRespuestasAnteriores() {
        var b = bloque();
        ProcesadorRespuestas.guardarBorrador(b, new EntregaBloqueDTO(1, List.of(new RespuestaCuestionarioDTO(1L, 2L))));
        assertThrows(IllegalArgumentException.class, () -> ProcesadorRespuestas.guardarBorrador(b,
                new EntregaBloqueDTO(1, List.of(new RespuestaCuestionarioDTO(1L, 1L), new RespuestaCuestionarioDTO(2L, 999L)))));
        assertEquals(2L, b.getPreguntas().getFirst().getRespuesta_seleccionada().getId_item_respuesta());
        assertNull(b.getPreguntas().getLast().getRespuesta_seleccionada());
    }

    @Test
    void noAceptaDuplicadosNiBloqueIncorrecto() {
        var b = bloque();
        var r = new RespuestaCuestionarioDTO(1L, 1L);
        assertThrows(IllegalArgumentException.class, () -> ProcesadorRespuestas.completar(b, new EntregaBloqueDTO(1, List.of(r,r))));
        assertThrows(IllegalArgumentException.class, () -> ProcesadorRespuestas.guardarBorrador(b, new EntregaBloqueDTO(2, List.of(r))));
        assertFalse(b.isCompleto());
    }
}
