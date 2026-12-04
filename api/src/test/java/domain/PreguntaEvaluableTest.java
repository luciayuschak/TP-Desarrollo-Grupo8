package domain;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PreguntaEvaluableTest {
    private final Item_respuesta si = new Item_respuesta(1L, 1, "SI");
    private final Item_respuesta no = new Item_respuesta(2L, 2, "NO");
    private final Item_respuesta ajena = new Item_respuesta(3L, 1, "OTRO");
    private final Tipo_respuesta tipo = new Tipo_respuesta(1L, "BINARIA", List.of(si, no));

    private Pregunta pregunta(Ponderacion_respuesta... pesos) {
        var pregunta = new Pregunta("P1", "Texto", null, new Factor(1L, "Factor", new Competencia(1L, "C") {}),
                tipo, List.of(pesos));
        pregunta.setId_pregunta(5L);
        return pregunta;
    }
    private static Ponderacion_respuesta peso(Item_respuesta item, String valor) {
        return Ponderacion_respuesta.conValorExacto(item, new BigDecimal(valor));
    }

    @Test
    void validaConDecimalesExactosAntesDeRedondear() {
        var p = pregunta(peso(si, "6.12345"), peso(no, "3.87655"));
        assertTrue(p.esEvaluable());
        assertEquals(5L, p.paraEvaluacion().getId_pregunta());
        assertEquals(6.1235, p.paraEvaluacion().getPonderacionRespuestas().getFirst().getPonderacion());
        assertEquals(new BigDecimal("6.12345"), p.getPonderacionRespuestas().getFirst().getValorExacto());
        assertFalse(pregunta(peso(si, "6"), peso(no, "3.99999")).esEvaluable());
    }

    @Test
    void rechazaPesosFaltantesRepetidosAjenosOFueraDeRango() {
        assertFalse(pregunta(peso(si, "10")).esEvaluable());
        assertFalse(pregunta(peso(si, "5"), peso(si, "5")).esEvaluable());
        assertFalse(pregunta(peso(si, "5"), peso(ajena, "5")).esEvaluable());
        assertFalse(pregunta(peso(si, "11"), peso(no, "-1")).esEvaluable());
        assertFalse(pregunta().esEvaluable());
    }
}
