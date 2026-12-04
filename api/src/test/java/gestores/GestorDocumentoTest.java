package gestores;

import dao.CandidatoDAO;
import dao.CaracteristicaPuestoDAO;
import dao.EvaluacionDAO;
import dao.PuestoDAO;
import dao.ResultadoCompetenciaDAO;
import domain.Candidato;
import domain.Caracteristica_puesto;
import domain.Competencia;
import domain.Cuestionario;
import domain.Empresa;
import domain.Enum_estado_cuestionario;
import domain.Enum_tipo_documento;
import domain.Evaluacion;
import domain.Puesto;
import domain.Resultado_por_competencia;
import domain.Usuario;
import dto.BusquedaPuestoDTO;
import dto.SolicitudMeritoDTO;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class GestorDocumentoTest {
    private PuestoDAO puestoDAO;
    private EvaluacionDAO evaluacionDAO;
    private CandidatoDAO candidatoDAO;
    private CaracteristicaPuestoDAO caracteristicaDAO;
    private ResultadoCompetenciaDAO resultadoDAO;
    private dao.PreguntaPorCuestionarioDAO preguntaCuestionarioDAO;
    private GestorDocumento gestor;

    @BeforeEach
    void iniciar() {
        puestoDAO = mock(PuestoDAO.class);
        evaluacionDAO = mock(EvaluacionDAO.class);
        candidatoDAO = mock(CandidatoDAO.class);
        caracteristicaDAO = mock(CaracteristicaPuestoDAO.class);
        resultadoDAO = mock(ResultadoCompetenciaDAO.class);
        preguntaCuestionarioDAO = mock(dao.PreguntaPorCuestionarioDAO.class);
        gestor = new GestorDocumento(puestoDAO, evaluacionDAO, candidatoDAO, caracteristicaDAO, resultadoDAO, preguntaCuestionarioDAO);
    }

    private void configurarPuesto() {
        var puesto = new Puesto(100, "Desarrollador Java", new Empresa(1L, "Empresa"));
        when(puestoDAO.buscar(eq(100), isNull(), isNull())).thenReturn(List.of(puesto));
        when(candidatoDAO.contarCandidatos(anyList())).thenReturn(Map.of(100, 4));
        when(evaluacionDAO.contarCandidatosPorEstado(anyList())).thenReturn(List.of(
                new domain.CantidadPorEstadoEvaluacion(100, 10L, Enum_estado_cuestionario.COMPLETO, 3),
                new domain.CantidadPorEstadoEvaluacion(100, 20L, Enum_estado_cuestionario.EN_PROCESO, 1)));
        when(evaluacionDAO.buscarPorPuesto(100)).thenReturn(List.of(
                new Evaluacion(10L, "Primera"), new Evaluacion(20L, "Segunda")));
    }

    private static Evaluacion conCandidatos(long idEvaluacion, long... paresCuestionario) {
        var evaluacion = new Evaluacion(idEvaluacion, "Evaluación " + idEvaluacion);
        for (long idCuestionario : paresCuestionario) {
            int nro = (int) (idCuestionario % 100);
            var usuario = new Usuario("Nombre" + nro, "Apellido" + nro,
                    "3000" + nro, Enum_tipo_documento.DNI);
            var candidato = new Candidato(nro, usuario);
            Enum_estado_cuestionario estado = idCuestionario == 104 ?
                    Enum_estado_cuestionario.EN_PROCESO : Enum_estado_cuestionario.COMPLETO;
            var cuestionario = new Cuestionario(idCuestionario, estado,
                    LocalDateTime.of(2026, 10, 20, 10, 0),
                    estado == Enum_estado_cuestionario.COMPLETO
                            ? LocalDateTime.of(2026, 10, 20, 11, 0) : null,
                    LocalDateTime.of(2026, 10, 20, 10, 45), 2);
            cuestionario.asociar(evaluacion, candidato);
            candidato.agregarCuestionario(cuestionario);
            evaluacion.agregarCandidato(candidato);
        }
        return evaluacion;
    }

    private static Competencia competencia(long id) {
        return new Competencia(id, "Competencia " + id) {};
    }

    private static Resultado_por_competencia resultado(long cuestionario, long comp, double valor) {
        return new Resultado_por_competencia(new Cuestionario(cuestionario), competencia(comp), valor);
    }

    private void definirMinimos() {
        when(caracteristicaDAO.buscarCaracteristicas(100)).thenReturn(List.of(
                new Caracteristica_puesto(competencia(1), 60.0),
                new Caracteristica_puesto(competencia(2), 50.0)));
    }

    @Test
    void exigeUnFiltroDePuestoYValidaCodigo() {
        assertThrows(IllegalArgumentException.class,
                () -> gestor.buscarPuestos(new BusquedaPuestoDTO(null, "  ", null)));
        assertThrows(IllegalArgumentException.class,
                () -> gestor.buscarPuestos(new BusquedaPuestoDTO("abc", null, null)));
        verifyNoInteractions(puestoDAO);
    }

    @Test
    void buscaPuestosYConvierteLosDatosSoloEnElGestor() {
        configurarPuesto();
        var encontrados = gestor.buscarPuestos(new BusquedaPuestoDTO(" 100 ", null, " "));
        assertEquals(1, encontrados.size());
        assertEquals(4, encontrados.getFirst().candidatos());
        assertEquals(1, encontrados.getFirst().evaluacionesCompletas());
    }

    @Test
    void generaOpcionesParaLosDesplegables() {
        when(puestoDAO.listarOpciones()).thenReturn(List.of(
                new Puesto(100, "Java", new Empresa(1L, "Empresa"))));
        var opciones = gestor.listarOpcionesPuestos();
        assertEquals(100, opciones.getFirst().codigo());
        assertEquals("Empresa", opciones.getFirst().empresa());
    }

    @Test
    void avisaCuandoPuestoNoTieneEvaluaciones() {
        configurarPuesto();
        when(evaluacionDAO.buscarPorPuesto(100)).thenReturn(List.of());
        assertThrows(IllegalStateException.class,
                () -> gestor.emitirOrdenMerito(new SolicitudMeritoDTO(100, true, List.of())));
        verifyNoInteractions(caracteristicaDAO, resultadoDAO, preguntaCuestionarioDAO);
    }

    @Test
    void noAceptaEvaluacionAjenaNiSeleccionVacia() {
        configurarPuesto();
        assertThrows(IllegalArgumentException.class,
                () -> gestor.emitirOrdenMerito(new SolicitudMeritoDTO(100, false, List.of(999L))));
        assertThrows(IllegalArgumentException.class,
                () -> gestor.emitirOrdenMerito(new SolicitudMeritoDTO(100, false, List.of())));
        verifyNoInteractions(caracteristicaDAO, resultadoDAO, preguntaCuestionarioDAO);
    }

    @Test
    void ordenaAprobadosPorEvaluacionSinCruzarPuntajesYConservaEstados() {
        configurarPuesto();
        definirMinimos();
        when(evaluacionDAO.buscarEvaluacionesConCandidatos(eq(100), anyList())).thenReturn(List.of(
                conCandidatos(10L, 101, 102, 103, 104),
                conCandidatos(20L, 201)));
        when(resultadoDAO.buscarResultados(eq(100), anyList())).thenReturn(Map.of(
                101L, List.of(resultado(101, 1, 70), resultado(101, 2, 60)),
                102L, List.of(resultado(102, 1, 90), resultado(102, 2, 70)),
                103L, List.of(resultado(103, 1, 95), resultado(103, 2, 40)),
                201L, List.of(resultado(201, 1, 80), resultado(201, 2, 90))));
        var reporte = gestor.emitirOrdenMerito(new SolicitudMeritoDTO(100, true, List.of(), "Consultor A"));
        assertEquals(5, reporte.candidatos().size());
        assertEquals("Consultor A", reporte.emitidoPor());
        assertNotNull(reporte.fechaEmision());
        assertEquals(2, reporte.candidatos().get(0).nroCandidato());
        assertEquals(10L, reporte.candidatos().get(0).idEvaluacion());
        assertEquals(160.0, reporte.candidatos().get(0).puntajeObtenido());
        assertNull(reporte.candidatos().get(0).puntajeMaximo());
        assertNull(reporte.candidatos().get(1).puntajeMaximo());
        assertEquals("ORDEN_MERITO", reporte.candidatos().get(1).grupo());
        assertEquals("EN_PROCESO", reporte.candidatos().get(2).grupo());
        assertNull(reporte.candidatos().get(2).puntajeObtenido());
        assertEquals("NO_ALCANZA_MINIMOS", reporte.candidatos().get(3).grupo());
        assertEquals(20L, reporte.candidatos().get(4).idEvaluacion());
        assertEquals(170.0, reporte.candidatos().get(4).puntajeObtenido());
    }

    @Test
    void muestraMaximoHistoricoEnLaMismaEscalaQueElPuntaje() {
        configurarPuesto();
        when(caracteristicaDAO.buscarCaracteristicas(100)).thenReturn(List.of(
                new Caracteristica_puesto(competencia(1), 5.0),
                new Caracteristica_puesto(competencia(2), 6.0)));
        when(evaluacionDAO.buscarEvaluacionesConCandidatos(eq(100), anyList()))
                .thenReturn(List.of(conCandidatos(10L, 101, 102)));
        when(resultadoDAO.buscarResultados(eq(100), anyList())).thenReturn(Map.of(
                101L, List.of(resultado(101, 1, 6), resultado(101, 2, 7)),
                102L, List.of(resultado(102, 1, 8), resultado(102, 2, 9))));
        when(preguntaCuestionarioDAO.buscarMaximosPorPregunta(anyList())).thenReturn(
                java.util.stream.LongStream.of(101L, 102L).boxed().flatMap(id -> java.util.stream.Stream.of(
                        new domain.MaximoPreguntaCuestionario(id, 1L, 11L, 1L, java.math.BigDecimal.valueOf(8)),
                        new domain.MaximoPreguntaCuestionario(id, 1L, 11L, 2L, java.math.BigDecimal.valueOf(8)),
                        new domain.MaximoPreguntaCuestionario(id, 2L, 21L, 3L, java.math.BigDecimal.valueOf(9)),
                        new domain.MaximoPreguntaCuestionario(id, 2L, 21L, 4L, java.math.BigDecimal.valueOf(9))))
                        .toList());
        var reporte = gestor.emitirOrdenMerito(new SolicitudMeritoDTO(100, false, List.of(10L)));
        assertEquals(17.0, reporte.candidatos().get(0).puntajeObtenido());
        assertEquals(17.0, reporte.candidatos().get(0).puntajeMaximo());
        assertEquals(13.0, reporte.candidatos().get(1).puntajeObtenido());
        assertEquals(17.0, reporte.candidatos().get(1).puntajeMaximo());
    }

    @Test
    void mismoCandidatoEnDosEvaluacionesTienePuntajesSeparados() {
        configurarPuesto();
        definirMinimos();

        var primera = conCandidatos(10L, 101);
        var segunda = conCandidatos(20L, 201);
        when(evaluacionDAO.buscarEvaluacionesConCandidatos(eq(100), anyList())).thenReturn(List.of(primera, segunda));
        when(resultadoDAO.buscarResultados(eq(100), anyList())).thenReturn(Map.of(
                101L, List.of(resultado(101, 1, 70), resultado(101, 2, 60)),
                201L, List.of(resultado(201, 1, 90), resultado(201, 2, 80))));
        var reporte = gestor.emitirOrdenMerito(new SolicitudMeritoDTO(100, true, List.of()));
        assertEquals(2, reporte.candidatos().size());
        assertEquals(1, reporte.candidatos().get(0).nroCandidato());
        assertEquals(1, reporte.candidatos().get(1).nroCandidato());
        assertEquals(130.0, reporte.candidatos().get(0).puntajeObtenido());
        assertEquals(170.0, reporte.candidatos().get(1).puntajeObtenido());
    }

    @Test
    void rechazaCuestionarioCompletoSinPuntajes() {
        configurarPuesto();
        definirMinimos();
        when(evaluacionDAO.buscarEvaluacionesConCandidatos(eq(100), anyList()))
                .thenReturn(List.of(conCandidatos(10L, 101)));
        when(resultadoDAO.buscarResultados(eq(100), anyList()))
                .thenReturn(Map.of(101L, List.of(resultado(101, 1, 90))));
        assertThrows(IllegalStateException.class,
                () -> gestor.emitirOrdenMerito(new SolicitudMeritoDTO(100, true, List.of())));
    }
}
