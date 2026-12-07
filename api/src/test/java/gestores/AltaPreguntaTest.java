package gestores;

import dao.CompetenciaDAO;
import dao.PonderacionRespuestaDAO;
import dao.FactorDAO;
import dao.ItemRespuestaDAO;
import dao.PreguntaDAO;
import dao.TipoRespuestaDAO;
import domain.Competencia;
import domain.Factor;
import domain.Item_respuesta;
import domain.Pregunta;
import domain.Tipo_respuesta;
import dto.AltaPreguntaDTO;
import dto.ModificarPreguntaDTO;
import domain.RegistroAuditoria;
import dto.PonderacionItemDTO;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AltaPreguntaTest {
    private static class DaoSimulado implements PreguntaDAO, CompetenciaDAO, FactorDAO, TipoRespuestaDAO, ItemRespuestaDAO {
        @Override public List<Pregunta> buscarPreguntasEvaluables(Integer codigo) { return List.of(); }
        int altas;
        int guardadosPonderaciones;
        boolean existeNombre;
        boolean existeTexto;
        Pregunta guardada;
        int modificaciones;
        int borradosPonderaciones;
        boolean eliminada;
        RegistroAuditoria auditoria;
        Long excluida;
        Competencia competencia = new Competencia(1L, "JAVA") {};
        Factor factor = new Factor(2L, "COLECCIONES", competencia);
        Tipo_respuesta tipo = new Tipo_respuesta(3L, "SI / NO", List.of(
                new Item_respuesta(10L, 1, "SI"), new Item_respuesta(11L, 2, "NO")));

        @Override public List<Pregunta> buscar(String a, String b, String c) { return List.of(); }
        @Override public List<String> listarNombresConFactoresActivos() { return List.of(); }
        @Override public List<String> listarNombresActivos(String comp) { return List.of(); }
        @Override public List<Competencia> listarActivas() { return List.of(competencia); }
        @Override public Optional<Competencia> buscarActivaPorId(Long id) {
            return competencia.getId_competencia().equals(id) ? Optional.of(competencia) : Optional.empty();
        }
        @Override public boolean existeCodigoCompetencia(Long codigo) { return false; }
        @Override public boolean existeNombreCompetencia(String nombre) { return false; }
        @Override public void guardarCompetencia(Competencia competencia) { throw new UnsupportedOperationException(); }
        @Override public List<Factor> buscarPorCompetencia(Long id) { return List.of(factor); }
        @Override public List<Factor> listarActivos() { return List.of(factor); }
        @Override public List<Integer> listarOrdenesOcupados(Long idCompetencia) { throw new UnsupportedOperationException(); }
        @Override public boolean existeCodigo(Long codigo) { return factor.getId_factor().equals(codigo); }
        @Override public boolean existeNombre(String nombre) { return factor.getNombre().equalsIgnoreCase(nombre); }
        @Override public boolean existeOrden(Long idCompetencia, Integer nroOrden) { throw new UnsupportedOperationException(); }
        @Override public void guardar(Factor factor) { throw new UnsupportedOperationException(); }
        @Override public List<Tipo_respuesta> listar() { return List.of(tipo); }
        @Override public boolean existeNombreTipoRespuesta(String nombre) { throw new UnsupportedOperationException(); }
        @Override public Long guardarTipoRespuesta(Tipo_respuesta tipo) { throw new UnsupportedOperationException(); }
        @Override public void guardarItemRespuesta(Long idTipoRespuesta, Item_respuesta item) { throw new UnsupportedOperationException(); }
        @Override public List<Item_respuesta> buscarPorTipo(Long id) { return tipo.getItems(); }
        @Override public Optional<Factor> buscarPorId(Long id) { return id == 2 ? Optional.of(factor) : Optional.empty(); }
        @Override public Optional<Tipo_respuesta> buscarTipoPorId(Long id) {
            return id == 3 ? Optional.of(tipo) : Optional.empty();
        }
        @Override public boolean existeNombreEnFactor(Long id, String nombre) { return existeNombre; }
        @Override public boolean existeTextoEnFactor(Long id, String pregunta) { return existeTexto; }
        @Override public Optional<Pregunta> buscarPreguntaActivaPorId(Long id) {
            return !eliminada && guardada != null && guardada.getId_pregunta().equals(id) ? Optional.of(guardada) : Optional.empty();
        }
        @Override public boolean existeNombreEnFactorExcepto(Long f, String n, Long id) { excluida = id; return existeNombre; }
        @Override public boolean existeTextoEnFactorExcepto(Long f, String t, Long id) { excluida = id; return existeTexto; }
        @Override public void actualizar(Pregunta pregunta) { modificaciones++; guardada = pregunta; }
        @Override public void eliminarLogicamente(Long id) { eliminada = true; }
        @Override public Pregunta guardar(Pregunta pregunta) {
            altas++;
            guardada = pregunta;
            guardada.setId_pregunta(55L);
            return guardada;
        }
    }

    private static GestorPreguntas crearGestor(DaoSimulado dao) {
        return new GestorPreguntas(dao, dao, dao, dao, dao, new PonderacionRespuestaDAO() {
            @Override public void guardar(Pregunta pregunta) {
                assertEquals(55L, pregunta.getId_pregunta());
                dao.guardadosPonderaciones++;
            }
            @Override public void eliminarPorPregunta(Long id) { dao.borradosPonderaciones++; }
        }, registro -> dao.auditoria = registro);
    }

    private AltaPreguntaDTO datos(BigDecimal primero, BigDecimal segundo) {
        return new AltaPreguntaDTO(1L, 2L, "  PREGUNTA A  ", "  ¿QUÉ ES JAVA?  ",
                "", 3L, List.of(new PonderacionItemDTO(10L, primero),
                        new PonderacionItemDTO(11L, segundo)));
    }

    @Test
    void creaPreguntaConPonderacionesPorItemYSumaExacta() {
        var dao = new DaoSimulado();
        var respuesta = crearGestor(dao).darDeAlta(datos(new BigDecimal("2.25"), new BigDecimal("7.75")));
        assertEquals(55L, respuesta.idPregunta());
        assertEquals("PREGUNTA A", dao.guardada.getNombrePregunta());
        assertEquals("¿QUÉ ES JAVA?", dao.guardada.getPregunta());
        assertNull(dao.guardada.getDescripcion());
        assertEquals(2, dao.guardada.getPonderacionRespuestas().size());
        assertEquals(10L, dao.guardada.getPonderacionRespuestas().getFirst().getItem_respuesta().getId_item_respuesta());
        assertEquals(2.25, dao.guardada.getPonderacionRespuestas().getFirst().getPonderacion());
        assertEquals(1, dao.altas);
        assertEquals(1, dao.guardadosPonderaciones);
    }

    @Test
    void noDejaGuardarSumaDistintaDeDiez() {
        var dao = new DaoSimulado();
        var error = assertThrows(IllegalArgumentException.class,
                () -> crearGestor(dao).darDeAlta(datos(new BigDecimal("5"), new BigDecimal("4"))));
        assertTrue(error.getMessage().contains("sumar exactamente 10"));
        assertEquals(0, dao.altas);
        assertEquals(0, dao.guardadosPonderaciones);
    }

    @Test
    void validaDecimalSinErroresDeComaFlotante() {
        var dao = new DaoSimulado();
        crearGestor(dao).darDeAlta(datos(new BigDecimal("0.1"), new BigDecimal("9.9")));
        assertEquals(1, dao.altas);
        assertEquals(1, dao.guardadosPonderaciones);
    }

    @Test
    void rechazaPonderacionesNegativasYAlternativasRepetidas() {
        var dao = new DaoSimulado();
        assertThrows(IllegalArgumentException.class,
                () -> crearGestor(dao).darDeAlta(datos(new BigDecimal("-1"), new BigDecimal("11"))));
        var repetidas = new AltaPreguntaDTO(1L, 2L, "A", "B", null, 3L, List.of(
                new PonderacionItemDTO(10L, BigDecimal.ONE),
                new PonderacionItemDTO(10L, BigDecimal.valueOf(9))));
        assertThrows(IllegalArgumentException.class,
                () -> crearGestor(dao).darDeAlta(repetidas));
        assertEquals(0, dao.altas);
        assertEquals(0, dao.guardadosPonderaciones);
    }

    @Test
    void rechazaItemsDeOtroTipoYFaltantes() {
        var dao = new DaoSimulado();
        var ajeno = new AltaPreguntaDTO(1L, 2L, "A", "B", null, 3L, List.of(
                new PonderacionItemDTO(10L, BigDecimal.ONE),
                new PonderacionItemDTO(99L, BigDecimal.valueOf(9))));
        assertThrows(IllegalArgumentException.class, () -> crearGestor(dao).darDeAlta(ajeno));
        var incompleta = new AltaPreguntaDTO(1L, 2L, "A", "B", null, 3L,
                List.of(new PonderacionItemDTO(10L, BigDecimal.TEN)));
        assertThrows(IllegalArgumentException.class, () -> crearGestor(dao).darDeAlta(incompleta));
        assertEquals(0, dao.altas);
        assertEquals(0, dao.guardadosPonderaciones);
    }

    @Test
    void validaLaCompetenciaDelFactor() {
        var dao = new DaoSimulado();
        var otraCompetencia = new AltaPreguntaDTO(99L, 2L, "A", "B", null, 3L,
                datos(BigDecimal.ONE, BigDecimal.valueOf(9)).ponderaciones());
        assertThrows(IllegalArgumentException.class,
                () -> crearGestor(dao).darDeAlta(otraCompetencia));
        assertEquals(0, dao.altas);
        assertEquals(0, dao.guardadosPonderaciones);
    }

    @Test
    void validaDuplicadosDeNombreYTextoIndependientemente() {
        var dao = new DaoSimulado();
        dao.existeNombre = true;
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> crearGestor(dao).darDeAlta(datos(BigDecimal.ONE, BigDecimal.valueOf(9))))
                .getMessage().contains("nombre"));
        dao.existeNombre = false;
        dao.existeTexto = true;
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> crearGestor(dao).darDeAlta(datos(BigDecimal.ONE, BigDecimal.valueOf(9))))
                .getMessage().contains("texto"));
        assertEquals(0, dao.altas);
        assertEquals(0, dao.guardadosPonderaciones);
    }

    @Test
    void informaTodasLasOmisionesEnUnaSolaRespuesta() {
        var dao = new DaoSimulado();
        var vacio = new AltaPreguntaDTO(null, null, " ", " ", null, null, null);
        String mensaje = assertThrows(IllegalArgumentException.class,
                () -> crearGestor(dao).darDeAlta(vacio)).getMessage();
        assertTrue(mensaje.contains("competencia"));
        assertTrue(mensaje.contains("factor"));
        assertTrue(mensaje.contains("nombre"));
        assertTrue(mensaje.contains("texto"));
        assertTrue(mensaje.contains("opción"));
        assertEquals(0, dao.altas);
        assertEquals(0, dao.guardadosPonderaciones);
    }

    @Test
    void devuelveOpcionesRealesDeEntidadesEnDto() {
        var gestor = crearGestor(new DaoSimulado());
        assertEquals("JAVA", gestor.competenciasAlta().getFirst().nombre());
        assertEquals("COLECCIONES", gestor.factoresAlta(1L).getFirst().nombre());
        assertEquals("SI / NO", gestor.tiposRespuestaAlta().getFirst().nombre());
        assertEquals(1, gestor.itemsRespuestaAlta(3L).getFirst().orden());
    }
    @Test
    void aplicaLimitesDeLongitudVigentes() {
        var dao = new DaoSimulado();
        var base = datos(BigDecimal.ONE, BigDecimal.valueOf(9));
        var nombreLargo = new AltaPreguntaDTO(1L, 2L, "A".repeat(41), base.pregunta(),
                null, 3L, base.ponderaciones());
        var preguntaLarga = new AltaPreguntaDTO(1L, 2L, base.nombrePregunta(), "B".repeat(501),
                null, 3L, base.ponderaciones());
        var descripcionLarga = new AltaPreguntaDTO(1L, 2L, base.nombrePregunta(), base.pregunta(),
                "C".repeat(401), 3L, base.ponderaciones());
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> crearGestor(dao).darDeAlta(nombreLargo)).getMessage().contains("40"));
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> crearGestor(dao).darDeAlta(preguntaLarga)).getMessage().contains("500"));
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> crearGestor(dao).darDeAlta(descripcionLarga)).getMessage().contains("400"));
        assertEquals(0, dao.altas);
        assertEquals(0, dao.guardadosPonderaciones);
    }

    @Test
    void aceptaLongitudesExactamenteEnElLimite() {
        var dao = new DaoSimulado();
        var base = datos(BigDecimal.ONE, BigDecimal.valueOf(9));
        var limite = new AltaPreguntaDTO(1L, 2L, "A".repeat(40), "B".repeat(500),
                "C".repeat(400), 3L, base.ponderaciones());
        crearGestor(dao).darDeAlta(limite);
        assertEquals(1, dao.altas);
        assertEquals(1, dao.guardadosPonderaciones);
        assertEquals(40, dao.guardada.getNombrePregunta().length());
        assertEquals(500, dao.guardada.getPregunta().length());
        assertEquals(400, dao.guardada.getDescripcion().length());
    }


    private ModificarPreguntaDTO modificacion(String nombre, String texto, String descripcion, BigDecimal primero, BigDecimal segundo) {
        return new ModificarPreguntaDTO(nombre, texto, descripcion, 3L, datos(primero, segundo).ponderaciones());
    }

    @Test
    void cu22RecuperaDatosYPonderacionesExistentes() {
        var dao = new DaoSimulado(); var gestor = crearGestor(dao);
        gestor.darDeAlta(datos(BigDecimal.ONE, BigDecimal.valueOf(9)));
        var detalle = gestor.obtener(55L);
        assertEquals("JAVA", detalle.competencia());
        assertEquals("COLECCIONES", detalle.factor());
        assertEquals("PREGUNTA A", detalle.nombrePregunta());
        assertEquals(3L, detalle.idTipoRespuesta());
        assertEquals(2, detalle.alternativas().size());
        assertEquals(0, detalle.alternativas().getFirst().ponderacion().compareTo(BigDecimal.ONE));
    }

    @Test
    void cu22ConservaIdYFactorYActualizaPonderaciones() {
        var dao = new DaoSimulado(); var gestor = crearGestor(dao);
        gestor.darDeAlta(datos(BigDecimal.ONE, BigDecimal.valueOf(9)));
        var detalle = gestor.modificar(55L, modificacion(" pregunta a ", "texto nuevo", " descripción ", BigDecimal.valueOf(4), BigDecimal.valueOf(6)));
        assertEquals(55L, detalle.idPregunta());
        assertEquals(55L, dao.excluida);
        assertEquals("PREGUNTA A", detalle.nombrePregunta());
        assertEquals("TEXTO NUEVO", detalle.pregunta());
        assertEquals("DESCRIPCIÓN", detalle.descripcion());
        assertEquals(2L, dao.guardada.getFactor().getId_factor());
        assertEquals(1, dao.modificaciones);
        assertEquals(1, dao.borradosPonderaciones);
        assertEquals(2, dao.guardadosPonderaciones);
        assertEquals(4.0, dao.guardada.getPonderacionRespuestas().getFirst().getPonderacion());
    }

    @Test
    void cu22InformaDuplicadosSinModificar() {
        var dao = new DaoSimulado(); var gestor = crearGestor(dao);
        gestor.darDeAlta(datos(BigDecimal.ONE, BigDecimal.valueOf(9)));
        dao.existeNombre = true; dao.existeTexto = true;
        String error = assertThrows(IllegalArgumentException.class, () -> gestor.modificar(55L,
                modificacion("OTRA", "OTRO TEXTO", null, BigDecimal.ONE, BigDecimal.valueOf(9)))).getMessage();
        assertTrue(error.contains("nombre")); assertTrue(error.contains("texto"));
        assertEquals(0, dao.modificaciones); assertEquals(0, dao.borradosPonderaciones);
    }

    @Test
    void cu22InformaOmisionesYLongitudesSinGuardar() {
        var dao = new DaoSimulado(); var gestor = crearGestor(dao);
        gestor.darDeAlta(datos(BigDecimal.ONE, BigDecimal.valueOf(9)));
        String error = assertThrows(IllegalArgumentException.class, () -> gestor.modificar(55L,
                new ModificarPreguntaDTO("", " ", "X".repeat(401), null, null))).getMessage();
        assertTrue(error.contains("nombre")); assertTrue(error.contains("texto"));
        assertTrue(error.contains("400")); assertTrue(error.contains("opción"));
        assertEquals(0, dao.modificaciones);
    }

    @Test
    void cu22RechazaPonderacionesInvalidasSinGuardar() {
        var dao = new DaoSimulado(); var gestor = crearGestor(dao);
        gestor.darDeAlta(datos(BigDecimal.ONE, BigDecimal.valueOf(9)));
        assertThrows(IllegalArgumentException.class, () -> gestor.modificar(55L,
                modificacion("A", "B", null, BigDecimal.ONE, BigDecimal.ONE)));
        assertThrows(IllegalArgumentException.class, () -> gestor.modificar(55L,
                modificacion("A", "B", null, new BigDecimal("-1"), new BigDecimal("11"))));
        assertThrows(IllegalArgumentException.class, () -> gestor.modificar(55L,
                new ModificarPreguntaDTO("A", "B", null, 3L, List.of(new PonderacionItemDTO(99L, BigDecimal.TEN)))));
        assertEquals(0, dao.modificaciones); assertEquals(0, dao.borradosPonderaciones);
    }

    @Test
    void cu23BajaLogicaRegistraUsuarioYNoBorraPonderaciones() {
        var dao = new DaoSimulado(); var gestor = crearGestor(dao);
        gestor.darDeAlta(datos(BigDecimal.ONE, BigDecimal.valueOf(9)));
        assertTrue(gestor.eliminar(55L, "CONSULTOR").contains("PREGUNTA A"));
        assertTrue(dao.eliminada);
        assertEquals(new RegistroAuditoria("CONSULTOR", "ELIMINAR", "PREGUNTA", 55L), dao.auditoria);
        assertEquals(0, dao.borradosPonderaciones);
        assertThrows(IllegalArgumentException.class, () -> gestor.obtener(55L));
        assertThrows(IllegalArgumentException.class, () -> gestor.eliminar(55L, "CONSULTOR"));
        assertThrows(IllegalArgumentException.class, () -> gestor.modificar(55L,
                modificacion("A", "B", null, BigDecimal.ONE, BigDecimal.valueOf(9))));
    }

    @Test
    void cu23NoEliminaSinUsuarioOIdValido() {
        var dao = new DaoSimulado(); var gestor = crearGestor(dao);
        gestor.darDeAlta(datos(BigDecimal.ONE, BigDecimal.valueOf(9)));
        assertThrows(IllegalArgumentException.class, () -> gestor.eliminar(55L, null));
        assertThrows(IllegalArgumentException.class, () -> gestor.eliminar(77L, "CONSULTOR"));
        assertFalse(dao.eliminada); assertNull(dao.auditoria);
    }
}
