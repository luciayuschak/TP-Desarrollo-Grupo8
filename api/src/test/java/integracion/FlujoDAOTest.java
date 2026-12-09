package integracion;

import api.Aplicacion;
import dao.EmpresaDAO;
import dao.UsuarioDAO;
import dto.*;
import gestores.GestorCuestionario;
import gestores.GestorOrdenMerito;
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
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;



@EnabledIfEnvironmentVariable(named = "DAO_INTEGRACION", matches = "true")
@SpringBootTest(classes = Aplicacion.class, webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
class FlujoDAOTest {
    @Autowired private JdbcTemplate jdbc;
    @Autowired private GestorPreguntas preguntas;
    @Autowired private GestorEvaluacion evaluaciones;
    @Autowired private GestorCuestionario cuestionarios;
    @Autowired private GestorOrdenMerito ordenMerito;
    @Autowired private EmpresaDAO empresas;
    @Autowired private UsuarioDAO usuarios;

    @Test
    void altaBusquedaEvaluacionCuestionarioYMeritoConSnapshots() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        String nombreCompetencia = "DAO " + sufijo;
        long competencia = id("INSERT INTO competencia(nombre) VALUES (?) RETURNING id_competencia", nombreCompetencia);
        long factor = id("INSERT INTO factor(id_competencia,nombre,nro_orden) VALUES (?,?,1) RETURNING id_factor", competencia, "Factor " + sufijo);
        long tipo = id("INSERT INTO tipo_respuesta(nombre) VALUES (?) RETURNING id_tipo_respuesta", "Tipo " + sufijo);
        long si = id("INSERT INTO item_respuesta(id_tipo_respuesta,orden,descripcion) VALUES (?,1,'SI') RETURNING id_item_respuesta", tipo);
        long no = id("INSERT INTO item_respuesta(id_tipo_respuesta,orden,descripcion) VALUES (?,2,'NO') RETURNING id_item_respuesta", tipo);
        long empresa = id("INSERT INTO empresa(nombre) VALUES (?) RETURNING id_empresa", "Empresa " + sufijo);
        int puesto = jdbc.queryForObject("SELECT COALESCE(MAX(codigo),0)+1 FROM puesto", Integer.class);
        jdbc.update("INSERT INTO puesto(codigo,id_empresa,nombre) VALUES (?,?,?)", puesto, empresa, "Puesto " + sufijo);
        jdbc.update("INSERT INTO caracteristica_puesto(codigo_puesto,id_competencia,ponderacion_competencia) VALUES (?,?,5)", puesto, competencia);
        String documento = "TEST" + sufijo;
        long usuario = id("INSERT INTO usuario_sistema(nombre,apellido,tipo_documento,documento) VALUES ('PRUEBA','DAO','PP',?) RETURNING id_usuario", documento);
        int candidato = jdbc.queryForObject("SELECT COALESCE(MAX(nro_candidato),0)+1 FROM candidato", Integer.class);
        jdbc.update("INSERT INTO candidato(nro_candidato,id_usuario) VALUES (?,?)", candidato, usuario);
        assertTrue(empresas.buscarPorId(empresa).isPresent());
        assertTrue(usuarios.buscarPorDocumento("PP", documento).isPresent());

        assertTrue(preguntas.competenciasAlta().stream().anyMatch(c -> c.id().equals(competencia)));
        assertEquals(1, preguntas.factoresAlta(competencia).size());
        assertEquals(2, preguntas.itemsRespuestaAlta(tipo).size());
        List<PonderacionItemDTO> pesos = List.of(new PonderacionItemDTO(si, BigDecimal.TEN),
                new PonderacionItemDTO(no, BigDecimal.ZERO));
        long p1 = preguntas.darDeAlta(new AltaPreguntaDTO(competencia, factor, "P1 " + sufijo,
                "Texto 1 " + sufijo, null, tipo, pesos)).idPregunta();
        preguntas.darDeAlta(new AltaPreguntaDTO(competencia, factor, "P2 " + sufijo,
                "Texto 2 " + sufijo, null, tipo, pesos));
        assertEquals(2, preguntas.buscar(new BusquedaPreguntaDTO(nombreCompetencia, null, null)).size());
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM pregunta_item_respuesta WHERE id_pregunta = ?", Integer.class, p1));
        assertEquals(1, evaluaciones.buscarCandidatos(null, null, candidato).size());
        var previa = evaluaciones.preparar(new SolicitudEvaluacionDTO(puesto,
                List.of(new CandidatoEvaluacionDTO(candidato, "DAO", "PRUEBA", "PP", documento, null))));
        var creada = evaluaciones.finalizar(new SolicitudEvaluacionDTO(puesto, previa.candidatos(), "Convocatoria", "Prueba DAO"));
        assertEquals("Prueba DAO", jdbc.queryForObject("SELECT descripcion FROM evaluacion WHERE id_evaluacion = ?", String.class, creada.idEvaluacion()));
        assertNotNull(jdbc.queryForObject("SELECT fecha_inicio FROM evaluacion WHERE id_evaluacion = ?", java.sql.Timestamp.class, creada.idEvaluacion()));
        assertEquals(1, ordenMerito.buscarEvaluaciones(puesto).size());
        assertThrows(IllegalStateException.class, () -> evaluaciones.verificarCandidatos(List.of(candidato)));


        long tipoNuevo = id("INSERT INTO tipo_respuesta(nombre) VALUES (?) RETURNING id_tipo_respuesta", "Tipo nuevo " + sufijo);
        long itemNuevoA = id("INSERT INTO item_respuesta(id_tipo_respuesta,orden,descripcion) VALUES (?,1,'A') RETURNING id_item_respuesta", tipoNuevo);
        long itemNuevoB = id("INSERT INTO item_respuesta(id_tipo_respuesta,orden,descripcion) VALUES (?,2,'B') RETURNING id_item_respuesta", tipoNuevo);
        var modificada = preguntas.modificar(p1, new ModificarPreguntaDTO("P1 " + sufijo,
                "TEXTO MODIFICADO", "Nueva descripción", tipoNuevo, List.of(
                new PonderacionItemDTO(itemNuevoA, BigDecimal.ZERO), new PonderacionItemDTO(itemNuevoB, BigDecimal.TEN))));
        assertEquals(tipoNuevo, modificada.idTipoRespuesta());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM pregunta_item_respuesta WHERE id_pregunta = ? AND id_item_respuesta IN (?,?)", Integer.class, p1, si, no));
        assertEquals("TEXTO MODIFICADO", modificada.pregunta());
        assertEquals(0, preguntas.obtener(p1).alternativas().getFirst().ponderacion().compareTo(BigDecimal.ZERO));
        preguntas.eliminar(p1, "CONSULTOR_PRUEBA");
        assertTrue(jdbc.queryForObject("SELECT eliminada FROM pregunta WHERE id_pregunta = ?", Boolean.class, p1));
        assertEquals(1, preguntas.buscar(new BusquedaPreguntaDTO(nombreCompetencia, null, null)).size());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM auditoria WHERE entidad_afectada = 'PREGUNTA' AND id_entidad = ? AND usuario = 'CONSULTOR_PRUEBA' AND accion = 'ELIMINAR' AND fecha_hora IS NOT NULL", Integer.class, p1));
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM pregunta_item_respuesta WHERE id_pregunta = ?", Integer.class, p1));
        var q = cuestionarios.autenticar(new IngresoCuestionarioDTO("PP", documento,
                creada.candidatos().getFirst().claveIngreso()));
        var estado = cuestionarios.iniciar(q.getId(), q.getCantidad_accesos());
        int contestadas = 0;
        while ("EN_PROCESO".equals(estado.estado())) {
            var bloque = estado.bloque();
            assertNotNull(bloque);
            var respuestas = bloque.preguntas().stream().map(p -> {
                assertNotEquals("TEXTO MODIFICADO", p.texto());
                return new RespuestaCuestionarioDTO(p.idPreguntaCuestionario(), si);
            }).toList();
            var entrega = new EntregaBloqueDTO(bloque.numero(), respuestas);
            var borrador = cuestionarios.guardarBorrador(q.getId(), q.getCantidad_accesos(), entrega);
            assertTrue(borrador.bloque().preguntas().stream().allMatch(p -> Long.valueOf(si).equals(p.respuestaGuardada())));
            estado = cuestionarios.enviarBloque(q.getId(), q.getCantidad_accesos(), entrega);
            contestadas += respuestas.size();
            assertTrue(contestadas <= 2);
        }
        assertEquals(2, contestadas);
        assertEquals("COMPLETO", estado.estado());
        var merito = ordenMerito.emitirOrdenMerito(new SolicitudMeritoDTO(puesto, false, List.of(creada.idEvaluacion())));
        assertEquals(1, merito.candidatos().size());
        assertEquals("Prueba DAO", merito.evaluaciones().getFirst().descripcion());
        assertNotNull(merito.evaluaciones().getFirst().fechaFin());
        assertEquals("ORDEN_MERITO", merito.candidatos().getFirst().grupo());
        assertEquals(10.0, merito.candidatos().getFirst().puntajeObtenido().doubleValue());
        assertEquals(10.0, merito.candidatos().getFirst().puntajeMaximo().doubleValue());
        assertEquals(10.0, creada.puntajeMaximo().doubleValue());
        assertEquals("PRUEBA", estado.nombre());
        assertEquals("DAO", estado.apellido());
        assertEquals(documento, estado.documento());
        assertNotNull(estado.fechaUltimoIngreso());
        var grilla = ordenMerito.buscarPuestos(new BusquedaPuestoDTO(String.valueOf(puesto), null, null));
        assertEquals(1, grilla.size());
        assertEquals(1, grilla.getFirst().candidatos());
        assertEquals(1, grilla.getFirst().evaluacionesCompletas());
    }

    @Test
    void mismoMaximoRealConSorteosIndividualesYBloqueoDeCandidatos() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        long competencia = id("INSERT INTO competencia(nombre) VALUES (?) RETURNING id_competencia", "Modelo " + sufijo);
        long factor = id("INSERT INTO factor(id_competencia,nombre,nro_orden) VALUES (?,?,1) RETURNING id_factor", competencia, "Factor " + sufijo);
        long tipo = id("INSERT INTO tipo_respuesta(nombre) VALUES (?) RETURNING id_tipo_respuesta", "Tipo M " + sufijo);
        long a = id("INSERT INTO item_respuesta(id_tipo_respuesta,orden,descripcion) VALUES (?,1,'A') RETURNING id_item_respuesta", tipo);
        long b = id("INSERT INTO item_respuesta(id_tipo_respuesta,orden,descripcion) VALUES (?,2,'B') RETURNING id_item_respuesta", tipo);
        long empresa = id("INSERT INTO empresa(nombre) VALUES (?) RETURNING id_empresa", "Empresa M " + sufijo);
        int puesto = jdbc.queryForObject("SELECT COALESCE(MAX(codigo),0)+1 FROM puesto", Integer.class);
        jdbc.update("INSERT INTO puesto(codigo,id_empresa,nombre) VALUES (?,?,?)", puesto, empresa, "Puesto M " + sufijo);
        jdbc.update("INSERT INTO caracteristica_puesto(codigo_puesto,id_competencia,ponderacion_competencia) VALUES (?,?,5)", puesto, competencia);
        int[] pesos = {10, 6, 9, 7};  
        for (int i = 0; i < pesos.length; i++) {
            preguntas.darDeAlta(new AltaPreguntaDTO(competencia, factor, "M" + i + " " + sufijo,
                    "Pregunta M" + i + " " + sufijo, null, tipo, List.of(
                    new PonderacionItemDTO(a, BigDecimal.valueOf(pesos[i])),
                    new PonderacionItemDTO(b, BigDecimal.valueOf(10-pesos[i])))));
        }
        var candidatos = new java.util.ArrayList<CandidatoEvaluacionDTO>();
        for (int i = 0; i < 3; i++) {
            String documento = "MOD" + sufijo + i;
            long usuario = id("INSERT INTO usuario_sistema(nombre,apellido,tipo_documento,documento) VALUES ('PRUEBA','MODELO','PP',?) RETURNING id_usuario", documento);
            int numero = jdbc.queryForObject("SELECT COALESCE(MAX(nro_candidato),0)+1 FROM candidato", Integer.class);
            jdbc.update("INSERT INTO candidato(nro_candidato,id_usuario) VALUES (?,?)", numero, usuario);
            candidatos.add(new CandidatoEvaluacionDTO(numero, "MODELO", "PRUEBA", "PP", documento, null));
        }
        var previa = evaluaciones.preparar(new SolicitudEvaluacionDTO(puesto, candidatos));
        var creada = evaluaciones.finalizar(new SolicitudEvaluacionDTO(puesto, previa.candidatos()));
        assertEquals(8.0, creada.puntajeMaximo().doubleValue());
        assertEquals(3, jdbc.queryForObject("SELECT COUNT(*) FROM cuestionario WHERE id_evaluacion = ? AND estado_cuestionario = 'ACTIVO'", Integer.class, creada.idEvaluacion()));
        assertThrows(IllegalStateException.class, () -> evaluaciones.verificarCandidatos(List.of(candidatos.getFirst().nroCandidato())));
        for (var candidato : creada.candidatos()) {
            var q = cuestionarios.autenticar(new IngresoCuestionarioDTO("PP", candidato.documento(), candidato.claveIngreso()));
            var estado = cuestionarios.iniciar(q.getId(), q.getCantidad_accesos());
            int cantidad = 0;
            while ("EN_PROCESO".equals(estado.estado())) {
                var bloque = estado.bloque();
                var respuestas = bloque.preguntas().stream()
                        .map(p -> new RespuestaCuestionarioDTO(p.idPreguntaCuestionario(), a)).toList();
                estado = cuestionarios.enviarBloque(q.getId(), q.getCantidad_accesos(), new EntregaBloqueDTO(bloque.numero(), respuestas));
                cantidad += respuestas.size();
            }
            assertEquals(2, cantidad);
            assertEquals("COMPLETO", estado.estado());
        }
        var reporte = ordenMerito.emitirOrdenMerito(new SolicitudMeritoDTO(puesto, false, List.of(creada.idEvaluacion())));
        assertEquals(3, reporte.candidatos().size());
        for (var detalle : reporte.candidatos()) {
            assertEquals(8.0, detalle.puntajeObtenido().doubleValue());
            assertEquals(8.0, detalle.puntajeMaximo().doubleValue());
        }
        // La segunda evaluación vence sin que dos candidatos vuelvan a ingresar.
        var segunda = evaluaciones.finalizar(new SolicitudEvaluacionDTO(puesto, previa.candidatos()));
        var numeros = creada.candidatos().stream().map(CandidatoEvaluacionDTO::nroCandidato).toList();
        jdbc.update("""
                UPDATE cuestionario SET fecha_activacion = LOCALTIMESTAMP - INTERVAL '2 days',
                    tiempo_max_activo_segundos = 60
                WHERE id_evaluacion = ? AND nro_candidato = ?
                """, segunda.idEvaluacion(), numeros.get(0));
        jdbc.update("""
                UPDATE cuestionario SET estado_cuestionario = 'EN_PROCESO',
                    fecha_activacion = LOCALTIMESTAMP - INTERVAL '2 days',
                    fecha_inicio = LOCALTIMESTAMP - INTERVAL '1 day', tiempo_max_segundos = 60
                WHERE id_evaluacion = ? AND nro_candidato = ?
                """, segunda.idEvaluacion(), numeros.get(1));
        assertThrows(IllegalStateException.class, () -> evaluaciones.verificarCandidatos(numeros));
        assertEquals("SIN_CONTESTAR", jdbc.queryForObject("SELECT estado_cuestionario FROM cuestionario WHERE id_evaluacion = ? AND nro_candidato = ?", String.class, segunda.idEvaluacion(), numeros.get(0)));
        assertEquals("INCOMPLETO", jdbc.queryForObject("SELECT estado_cuestionario FROM cuestionario WHERE id_evaluacion = ? AND nro_candidato = ?", String.class, segunda.idEvaluacion(), numeros.get(1)));
        assertEquals("ACTIVO", jdbc.queryForObject("SELECT estado_cuestionario FROM cuestionario WHERE id_evaluacion = ? AND nro_candidato = ?", String.class, segunda.idEvaluacion(), numeros.get(2)));
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM cuestionario WHERE id_evaluacion = ? AND fecha_fin IS NOT NULL", Integer.class, segunda.idEvaluacion()));
        var nueva = evaluaciones.finalizar(new SolicitudEvaluacionDTO(puesto, previa.candidatos().subList(0, 2)));
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM cuestionario WHERE id_evaluacion = ? AND estado_cuestionario = 'ACTIVO'", Integer.class, nueva.idEvaluacion()));
        assertEquals(3, jdbc.queryForObject("SELECT COUNT(*) FROM cuestionario WHERE id_evaluacion = ? AND estado_cuestionario = 'COMPLETO'", Integer.class, creada.idEvaluacion()));

        // Finalizar también debe cerrar un vencido sin una comprobación previa.
        jdbc.update("UPDATE cuestionario SET fecha_activacion = LOCALTIMESTAMP - INTERVAL '2 days', tiempo_max_activo_segundos = 60 WHERE id_evaluacion = ? AND nro_candidato = ?", segunda.idEvaluacion(), numeros.get(2));
        var directa = evaluaciones.finalizar(new SolicitudEvaluacionDTO(puesto, previa.candidatos().subList(2, 3)));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM cuestionario WHERE id_evaluacion = ? AND estado_cuestionario = 'ACTIVO'", Integer.class, directa.idEvaluacion()));
        assertEquals("SIN_CONTESTAR", jdbc.queryForObject("SELECT estado_cuestionario FROM cuestionario WHERE id_evaluacion = ? AND nro_candidato = ?", String.class, segunda.idEvaluacion(), numeros.get(2)));
    }

    private long id(String sql, Object... parametros) {
        return jdbc.queryForObject(sql, Long.class, parametros);
    }
}
