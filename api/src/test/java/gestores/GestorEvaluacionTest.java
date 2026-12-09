package gestores;

import dao.BloqueCuestionarioDAO;
import dao.CandidatoDAO;
import dao.CaracteristicaPuestoDAO;
import dao.CuestionarioDAO;
import dao.EvaluacionDAO;
import dao.PreguntaDAO;
import dao.PreguntaPorCuestionarioDAO;
import dao.PuestoDAO;
import domain.Candidato;
import domain.Caracteristica_puesto;
import domain.Competencia;
import domain.Cuestionario;
import domain.Empresa;
import domain.Evaluacion;
import domain.Factor;
import domain.Pregunta;
import domain.Puesto;
import domain.Usuario;
import domain.Enum_tipo_documento;
import dto.CandidatoEvaluacionDTO;
import dto.SolicitudEvaluacionDTO;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class GestorEvaluacionTest {
    private EvaluacionDAO evaluaciones;
    private PuestoDAO puestos;
    private CandidatoDAO candidatoDAO;
    private CaracteristicaPuestoDAO caracteristicaDAO;
    private PreguntaDAO preguntaDAO;
    private CuestionarioDAO cuestionarioDAO;
    private BloqueCuestionarioDAO bloqueDAO;
    private PreguntaPorCuestionarioDAO preguntaCuestionarioDAO;
    private GestorEvaluacion gestor;
    private final Competencia competenciaJava = new Competencia(10L, "JAVA") {};
    private final Competencia equipo = new Competencia(11L, "EQUIPO") {};
    private final Puesto puesto = new Puesto(100, "DESARROLLADOR", new Empresa(1L, "EMPRESA"));
    private final Candidato ana = candidato(1, "ANA", "GARCÍA");
    private final Candidato bruno = candidato(2, "BRUNO", "LÓPEZ");

    private static Candidato candidato(int numero, String nombre, String apellido) {
        return new Candidato(numero, new Usuario(nombre, apellido, "30111222",
                Enum_tipo_documento.DNI));
    }
    private static Pregunta pregunta(long id, long factorId, Competencia comp) {
        var p = new Pregunta(id, "PREGUNTA " + id, new Factor(factorId, "FACTOR " + factorId, comp));
        double maximo = id == 3 ? 6.0 : 8.0;
        p.agregarPonderacion(new domain.Ponderacion_respuesta(new domain.Item_respuesta(1L, 1, "SI"), maximo));
        p.agregarPonderacion(new domain.Ponderacion_respuesta(new domain.Item_respuesta(2L, 2, "NO"), 10.0 - maximo));
        return p;
    }
    private CandidatoEvaluacionDTO dto(Candidato c, String clave) {
        var u = c.getUsuario();
        return new CandidatoEvaluacionDTO(c.getNro_candidato(), u.getApellido(),
                u.getNombre(), "DNI", u.getDocumento(), clave);
    }
    private SolicitudEvaluacionDTO solicitud(String clave1, String clave2) {
        return new SolicitudEvaluacionDTO(100, List.of(dto(ana, clave1), dto(bruno, clave2)));
    }

    @BeforeEach
    void configurar() {
        evaluaciones = mock(EvaluacionDAO.class);
        puestos = mock(PuestoDAO.class);
        candidatoDAO = mock(CandidatoDAO.class);
        caracteristicaDAO = mock(CaracteristicaPuestoDAO.class);
        preguntaDAO = mock(PreguntaDAO.class);
        cuestionarioDAO = mock(CuestionarioDAO.class);
        bloqueDAO = mock(BloqueCuestionarioDAO.class);
        preguntaCuestionarioDAO = mock(PreguntaPorCuestionarioDAO.class);
        gestor = new GestorEvaluacion(evaluaciones, puestos, candidatoDAO, caracteristicaDAO, preguntaDAO, cuestionarioDAO, bloqueDAO, preguntaCuestionarioDAO, 3);
        when(puestos.buscar(eq(100), isNull(), isNull())).thenReturn(List.of(puesto));
        when(candidatoDAO.buscarPorNumeros(anyList())).thenReturn(List.of(ana, bruno));
        when(candidatoDAO.bloquearYBuscarCandidatos(anyList())).thenReturn(List.of(ana, bruno));
        when(candidatoDAO.buscarConCuestionarioPendiente(anyList())).thenReturn(List.of());
        when(cuestionarioDAO.buscarPendientesPorCandidatos(anyList())).thenReturn(List.of());
        when(caracteristicaDAO.buscarCaracteristicas(eq(100))).thenReturn(List.of(
                new Caracteristica_puesto(competenciaJava, 60.0), new Caracteristica_puesto(equipo, 50.0)));
        when(preguntaDAO.buscarPreguntasEvaluables(eq(100))).thenReturn(List.of(
                pregunta(1, 101, competenciaJava), pregunta(2, 101, competenciaJava), pregunta(3, 101, competenciaJava),
                pregunta(4, 102, competenciaJava), pregunta(5, 102, competenciaJava),
                pregunta(6, 103, equipo), pregunta(7, 103, equipo)));
        doAnswer(invocacion -> {
            Evaluacion evaluacion = invocacion.getArgument(0);
            evaluacion.setId_evaluacion(55L);
            return null;
        }).when(evaluaciones).guardar(any(Evaluacion.class));
        when(cuestionarioDAO.guardar(any())).thenReturn(101L, 102L);
        when(bloqueDAO.guardar(anyLong(), any())).thenReturn(201L, 202L, 203L, 204L);
    }

    private Cuestionario pendiente(long id, domain.Enum_estado_cuestionario estado, boolean vencido) {
        var ahora = LocalDateTime.now();
        var fecha = ahora.minusSeconds(vencido ? 3600 : 0);
        return new Cuestionario(id, estado, fecha,
                estado == domain.Enum_estado_cuestionario.EN_PROCESO ? fecha : null,
                null, null, 1, 5, 1800, 1800, "hash", null, ana);
    }

    @Test
    void cierraActivosYEnProcesoVencidosAntesDeConsultarDisponibilidad() {
        var activo = pendiente(1, domain.Enum_estado_cuestionario.ACTIVO, true);
        var iniciado = pendiente(2, domain.Enum_estado_cuestionario.EN_PROCESO, true);
        when(cuestionarioDAO.buscarPendientesPorCandidatos(anyList())).thenReturn(List.of(activo, iniciado));
        gestor.verificarCandidatos(List.of(1, 2));
        assertEquals(domain.Enum_estado_cuestionario.SIN_CONTESTAR, activo.getEstado_cuestionario());
        assertEquals(domain.Enum_estado_cuestionario.INCOMPLETO, iniciado.getEstado_cuestionario());
        assertNotNull(activo.getFecha_fin());
        assertNotNull(iniciado.getFecha_fin());
        var orden = inOrder(candidatoDAO, cuestionarioDAO);
        orden.verify(candidatoDAO).bloquearYBuscarCandidatos(anyList());
        orden.verify(cuestionarioDAO).buscarPendientesPorCandidatos(anyList());
        orden.verify(cuestionarioDAO).actualizar(activo);
        orden.verify(cuestionarioDAO).actualizar(iniciado);
        orden.verify(candidatoDAO).buscarConCuestionarioPendiente(anyList());
    }

    @Test
    void noCierraCuestionariosVigentesNiPermiteReevaluarlos() {
        var activo = pendiente(1, domain.Enum_estado_cuestionario.ACTIVO, false);
        var iniciado = pendiente(2, domain.Enum_estado_cuestionario.EN_PROCESO, false);
        when(cuestionarioDAO.buscarPendientesPorCandidatos(anyList())).thenReturn(List.of(activo, iniciado));
        when(candidatoDAO.buscarConCuestionarioPendiente(anyList())).thenReturn(List.of(ana));
        assertThrows(CandidatosConCuestionarioPendienteException.class, () -> gestor.verificarCandidatos(List.of(1, 2)));
        verify(cuestionarioDAO, never()).actualizar(any());
        assertNull(activo.getFecha_fin());
        assertNull(iniciado.getFecha_fin());
    }

    @Test
    void finalizarVuelveAComprobarVencimientoAntesDeGuardar() {
        var activo = pendiente(1, domain.Enum_estado_cuestionario.ACTIVO, true);
        when(cuestionarioDAO.buscarPendientesPorCandidatos(anyList())).thenReturn(List.of(activo));
        gestor.finalizar(solicitud("A1234567", "B1234567"));
        var orden = inOrder(cuestionarioDAO, evaluaciones);
        orden.verify(cuestionarioDAO).actualizar(activo);
        orden.verify(evaluaciones).guardar(any());
        assertEquals(domain.Enum_estado_cuestionario.SIN_CONTESTAR, activo.getEstado_cuestionario());
    }

    @Test
    void noBuscarSinFiltros() {
        assertThrows(IllegalArgumentException.class, () -> gestor.buscarCandidatos("", "", null));
        verify(candidatoDAO, never()).buscarCandidatos(any(), any(), any());
    }

    @Test
    void noPrepararSiHayCandidatoPendiente() {
        when(candidatoDAO.buscarConCuestionarioPendiente(anyList())).thenReturn(List.of(ana));
        var e = assertThrows(IllegalStateException.class,
                () -> gestor.preparar(solicitud(null, null)));
        assertTrue(e.getMessage().contains("GARCÍA"));
    }

    @Test
    void noPrepararCandidatosInexistentes() {
        when(candidatoDAO.bloquearYBuscarCandidatos(anyList())).thenReturn(List.of(ana));
        assertThrows(IllegalArgumentException.class, () -> gestor.preparar(solicitud(null, null)));
    }

    @Test
    void competenciaSinFactorDeDosPreguntasNoEsEvaluable() {
        when(preguntaDAO.buscarPreguntasEvaluables(eq(100))).thenReturn(List.of(
                pregunta(1, 101, competenciaJava), pregunta(2, 101, competenciaJava), pregunta(3, 102, equipo)));
        var vista = gestor.obtenerPuesto(100);
        assertFalse(vista.competencias().stream().filter(c -> c.nombre().equals("EQUIPO"))
                .findFirst().orElseThrow().evaluable());
        assertThrows(IllegalStateException.class, () -> gestor.preparar(solicitud(null, null)));
    }

    @Test
    void clavesAleatoriasOchoCaracteresConLetrasYNumeros() {
        var previa = gestor.preparar(solicitud(null, null));
        assertEquals(2, previa.candidatos().size());
        assertNotEquals(previa.candidatos().get(0).claveIngreso(), previa.candidatos().get(1).claveIngreso());
        for (var candidato : previa.candidatos()) {
            assertTrue(candidato.claveIngreso().matches("[A-Z0-9]{8}"));
            assertTrue(candidato.claveIngreso().matches(".*[A-Z].*"));
            assertTrue(candidato.claveIngreso().matches(".*[0-9].*"));
        }
    }

    @Test
    void finalesCompartenElMismoMaximoYSusClavesSeHashean() {
        var respuesta = gestor.finalizar(new SolicitudEvaluacionDTO(100,
                solicitud("A1234567", "B1234567").candidatos(), "Convocatoria", "Prueba de selección"));
        assertEquals("Convocatoria", respuesta.nombreEvaluacion());
        assertEquals("Prueba de selección", respuesta.descripcion());
        assertNotNull(respuesta.fechaInicio());
        assertEquals(55L, respuesta.idEvaluacion());
        var captor = ArgumentCaptor.forClass(Evaluacion.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Cuestionario> captorCuestionarios = ArgumentCaptor.forClass(Cuestionario.class);
        verify(evaluaciones).guardar(captor.capture());
        verify(cuestionarioDAO, times(2)).guardar(captorCuestionarios.capture());
        verify(bloqueDAO, times(4)).guardar(anyLong(), any());
        verify(preguntaCuestionarioDAO, times(12)).guardar(anyLong(), any());
        verify(bloqueDAO, times(2)).guardar(eq(101L), any());
        verify(bloqueDAO, times(2)).guardar(eq(102L), any());
        for (long idBloque : List.of(201L, 202L, 203L, 204L))
            verify(preguntaCuestionarioDAO, times(3)).guardar(eq(idBloque), any());
        var orden = inOrder(evaluaciones, cuestionarioDAO, bloqueDAO, preguntaCuestionarioDAO);
        orden.verify(evaluaciones).guardar(any());
        orden.verify(cuestionarioDAO).guardar(any());
        orden.verify(bloqueDAO).guardar(eq(101L), any());
        orden.verify(preguntaCuestionarioDAO, times(3)).guardar(eq(201L), any());
        var evaluacion = captor.getValue();
        assertEquals(respuesta.descripcion(), evaluacion.getDescripcion());
        assertEquals(respuesta.fechaInicio(), evaluacion.getFecha_inicio());
        var cuestionarios = captorCuestionarios.getAllValues();
        assertEquals(2, evaluacion.getCandidatos().size());
        assertEquals(2, cuestionarios.size());
        assertEquals("ACTIVO", cuestionarios.get(0).getEstado_cuestionario().name());
        assertEquals(0, cuestionarios.get(0).getCantidad_accesos());
        assertTrue(cuestionarios.get(0).getHash_clave_ingreso().startsWith("PBKDF2WithHmacSHA256:"));
        assertFalse(cuestionarios.get(0).getHash_clave_ingreso().contains("A1234567"));
        assertNotEquals(cuestionarios.get(0).getHash_clave_ingreso(), cuestionarios.get(1).getHash_clave_ingreso());
        var modelos = cuestionarios.stream().map(q -> q.getBloques().stream()
                .flatMap(b -> b.getPreguntas().stream())
                .map(p -> p.getPregunta().getId_pregunta()).toList()).toList();
        var maximos = cuestionarios.stream().map(q -> q.getBloques().stream()
                .flatMap(b -> b.getPreguntas().stream())
                .collect(Collectors.groupingBy(p -> p.getPregunta().getFactor().getId_factor(),
                        Collectors.summingDouble(p -> p.getPregunta().getPonderacionRespuestas().stream()
                                .mapToDouble(domain.Ponderacion_respuesta::getPonderacion).max().orElseThrow())))).toList();
        assertEquals(maximos.get(0), maximos.get(1));
        assertEquals(3, maximos.get(0).size());
        assertEquals(6, modelos.get(1).stream().distinct().count());

        assertEquals(6, modelos.get(0).size());
        assertEquals(2, cuestionarios.get(0).getBloques().size());
        assertEquals(6, modelos.get(0).stream().distinct().count());
        assertEquals(2, modelos.get(0).stream().filter(id -> id == 1 || id == 2 || id == 3).count());
    }

    @Test
    void noFinalizarConClavesRepetidas() {
        assertThrows(IllegalArgumentException.class,
                () -> gestor.finalizar(solicitud("A1234567", "A1234567")));
        verify(evaluaciones, never()).guardar(any());
        verifyNoInteractions(cuestionarioDAO, bloqueDAO, preguntaCuestionarioDAO);
    }

    @Test
    void revalidaPendientesDuranteFinalizacion() {
        when(candidatoDAO.buscarConCuestionarioPendiente(anyList())).thenReturn(List.of(bruno));
        assertThrows(CandidatosConCuestionarioPendienteException.class,
                () -> gestor.finalizar(solicitud("A1234567", "B1234567")));
        verify(evaluaciones, never()).guardar(any());
        verify(cuestionarioDAO).buscarPendientesPorCandidatos(List.of(1, 2));
        verify(cuestionarioDAO, never()).actualizar(any());
        verify(cuestionarioDAO, never()).guardar(any());
        verifyNoInteractions(bloqueDAO, preguntaCuestionarioDAO);
    }

    @Test
    void noAceptaClavesSinLetrasYNumeros() {
        assertThrows(IllegalArgumentException.class,
                () -> gestor.finalizar(solicitud("ABCDEFGH", "B1234567")));
        assertThrows(IllegalArgumentException.class,
                () -> gestor.finalizar(solicitud("12345678", "B1234567")));
    }
}
