package integracion;

import api.Aplicacion;
import dao.PreguntaDAO;
import dto.AltaPreguntaDTO;
import dto.PonderacionItemDTO;
import gestores.GestorEvaluacion;
import gestores.GestorPreguntas;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "DAO_INTEGRACION", matches = "true")
@SpringBootTest(classes = Aplicacion.class, webEnvironment = SpringBootTest.WebEnvironment.NONE)
class HibernateDAOTest {
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PlatformTransactionManager transacciones;
    @Autowired private GestorPreguntas gestorPreguntas;
    @Autowired private GestorEvaluacion gestorEvaluacion;
    @Autowired private PreguntaDAO preguntas;

    @Test
    void jpaYJdbcCompartenTransaccionYLasReglasSeAplicanEnElGestor() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        String nombre = "ORM " + sufijo;
        new TransactionTemplate(transacciones).executeWithoutResult(tx -> {
            long competencia = id("INSERT INTO competencia(nombre) VALUES (?) RETURNING id_competencia", nombre);
            long factor = id("INSERT INTO factor(id_competencia,nombre) VALUES (?,?) RETURNING id_factor", competencia, nombre);
            long tipo = id("INSERT INTO tipo_respuesta(nombre) VALUES (?) RETURNING id_tipo_respuesta", nombre);
            long si = id("INSERT INTO item_respuesta(id_tipo_respuesta,orden,descripcion) VALUES (?,1,'SI') RETURNING id_item_respuesta", tipo);
            long no = id("INSERT INTO item_respuesta(id_tipo_respuesta,orden,descripcion) VALUES (?,2,'NO') RETURNING id_item_respuesta", tipo);
            long empresa = id("INSERT INTO empresa(nombre) VALUES (?) RETURNING id_empresa", nombre);
            int puesto = jdbc.queryForObject("SELECT COALESCE(MAX(codigo),0)+1 FROM puesto", Integer.class);
            jdbc.update("INSERT INTO puesto(codigo,id_empresa,nombre) VALUES (?,?,?)", puesto, empresa, nombre);
            jdbc.update("INSERT INTO caracteristica_puesto(codigo_puesto,id_competencia,ponderacion_competencia) VALUES (?,?,5)", puesto, competencia);
            var pesos = List.of(new PonderacionItemDTO(si, new BigDecimal("6.12345")),
                    new PonderacionItemDTO(no, new BigDecimal("3.87655")));
            long p1 = gestorPreguntas.darDeAlta(new AltaPreguntaDTO(competencia, factor, "P1 " + sufijo,
                    "Texto 1 " + sufijo, null, tipo, pesos)).idPregunta();
            BigDecimal persistido = jdbc.queryForObject("SELECT ponderacion FROM pregunta_item_respuesta WHERE id_pregunta=? AND id_item_respuesta=?",
                    BigDecimal.class, p1, si);
            assertEquals(0, new BigDecimal("6.12345").compareTo(persistido));
            long invalida = id("INSERT INTO pregunta(id_factor,id_tipo_respuesta,nombre_pregunta,pregunta) VALUES (?,?,?,?) RETURNING id_pregunta",
                    factor, tipo, "P2 " + sufijo, "Texto 2 " + sufijo);
            jdbc.update("INSERT INTO pregunta_item_respuesta(id_pregunta,id_item_respuesta,ponderacion) VALUES (?,?,10)", invalida, si);
            assertEquals(2, preguntas.buscarPreguntasActivasDelPuesto(puesto).size());
            assertFalse(gestorEvaluacion.obtenerPuesto(puesto).competencias().getFirst().evaluable());
            gestorPreguntas.darDeAlta(new AltaPreguntaDTO(competencia, factor, "P3 " + sufijo,
                    "Texto 3 " + sufijo, null, tipo, pesos));
            assertTrue(gestorEvaluacion.obtenerPuesto(puesto).competencias().getFirst().evaluable());
            tx.setRollbackOnly();
        });
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM competencia WHERE nombre=?", Integer.class, nombre));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM pregunta WHERE nombre_pregunta=?", Integer.class, "P1 " + sufijo));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM pregunta WHERE nombre_pregunta=?", Integer.class, "P3 " + sufijo));
    }

    private long id(String sql, Object... parametros) { return jdbc.queryForObject(sql, Long.class, parametros); }
}
