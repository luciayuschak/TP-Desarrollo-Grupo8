package integracion;

import api.Aplicacion;
import dto.AltaOpcionRespuestaDTO;
import dto.AltaOpcionRespuestaDTO.Alternativa;
import dto.AltaPreguntaDTO;
import dto.PonderacionItemDTO;
import gestores.GestorOpcionesRespuesta;
import gestores.GestorPreguntas;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "DAO_INTEGRACION", matches = "true")
@SpringBootTest(classes = Aplicacion.class, webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
class AltaOpcionRespuestaDAOTest {
    @Autowired private JdbcTemplate jdbc;
    @Autowired private GestorOpcionesRespuesta gestor;
    @Autowired private GestorPreguntas preguntas;

    @Test void registraCatalogoYPermiteUsarloEnAltaDePregunta() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        var creada = gestor.darDeAlta(new AltaOpcionRespuestaDTO("Frecuencia " + sufijo, " Escala de prueba ", List.of(
                new Alternativa(BigDecimal.valueOf(3), "Siempre"), new Alternativa(BigDecimal.ONE, "Nunca"), new Alternativa(BigDecimal.valueOf(2), "A veces"))));
        assertEquals("ESCALA DE PRUEBA", jdbc.queryForObject("SELECT descripcion FROM tipo_respuesta WHERE id_tipo_respuesta = ?", String.class, creada.id()));
        assertEquals(3, jdbc.queryForObject("SELECT COUNT(*) FROM item_respuesta WHERE id_tipo_respuesta = ?", Integer.class, creada.id()));
        assertEquals(creada.id(), gestor.buscar("frecuencia " + sufijo).getFirst().id());
        assertTrue(preguntas.tiposRespuestaAlta().stream().anyMatch(t -> t.id().equals(creada.id())));
        var alternativas = preguntas.itemsRespuestaAlta(creada.id());
        assertEquals(List.of("NUNCA", "A VECES", "SIEMPRE"), alternativas.stream().map(dto.ItemRespuestaDTO::descripcion).toList());
        Long competencia = jdbc.queryForObject("INSERT INTO competencia(nombre) VALUES (?) RETURNING id_competencia", Long.class, "COMP " + sufijo);
        Long factor = jdbc.queryForObject("INSERT INTO factor(nombre,id_competencia,nro_orden) VALUES (?,?,1) RETURNING id_factor", Long.class, "FACTOR " + sufijo, competencia);
        var pregunta = preguntas.darDeAlta(new AltaPreguntaDTO(competencia, factor, "PREGUNTA " + sufijo, "¿CON QUÉ FRECUENCIA?", null, creada.id(), List.of(
                new PonderacionItemDTO(alternativas.get(0).id(), BigDecimal.ZERO),
                new PonderacionItemDTO(alternativas.get(1).id(), new BigDecimal("3")),
                new PonderacionItemDTO(alternativas.get(2).id(), new BigDecimal("7")))));
        assertEquals(3, jdbc.queryForObject("SELECT COUNT(*) FROM pregunta_item_respuesta WHERE id_pregunta = ?", Integer.class, pregunta.idPregunta()));
    }
}
