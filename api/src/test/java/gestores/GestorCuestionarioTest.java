package gestores;

import dao.BloqueCuestionarioDAO;
import dao.CuestionarioDAO;
import dao.PreguntaPorCuestionarioDAO;
import dao.ResultadoCompetenciaDAO;
import domain.Bloque_cuestionario;
import domain.Candidato;
import domain.Competencia;
import domain.Cuestionario;
import domain.Empresa;
import domain.Enum_estado_cuestionario;
import domain.Enum_tipo_documento;
import domain.Evaluacion;
import domain.Factor;
import domain.Item_respuesta;
import domain.Ponderacion_respuesta;
import domain.Pregunta;
import domain.Pregunta_por_cuestionario;
import domain.Puesto;
import domain.Resultado_por_competencia;
import domain.Usuario;
import dto.*;
import java.time.*;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class GestorCuestionarioTest {
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-11-03T17:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime AHORA = LocalDateTime.now(RELOJ);
    private CuestionarioDAO dao;
    private BloqueCuestionarioDAO bloqueDAO;
    private PreguntaPorCuestionarioDAO preguntaCuestionarioDAO;
    private ResultadoCompetenciaDAO resultadoDAO;

    private GestorCuestionario gestor;
    private Cuestionario cuestionario;
    private List<Bloque_cuestionario> bloques;

    private static String hash(String clave) {
        try {
            byte[] sal = "1234567890123456".getBytes(java.nio.charset.StandardCharsets.UTF_8);
            PBEKeySpec especificacion = new PBEKeySpec(clave.toCharArray(), sal, 160_000, 256);
            byte[] contenido = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(especificacion).getEncoded();
            return "PBKDF2WithHmacSHA256:160000:" + Base64.getEncoder().encodeToString(sal)
                    + ":" + Base64.getEncoder().encodeToString(contenido);
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    private Cuestionario crear(Enum_estado_cuestionario estado, int accesos,
                               LocalDateTime activacion, LocalDateTime inicio) {
        var candidato = new Candidato(2, new Usuario("BRUNO", "LOPEZ", "30222333", Enum_tipo_documento.DNI));
        var evaluacion = new Evaluacion("PRUEBA", new Puesto(100,"PUESTO", new Empresa(10L,"EMPRESA")));
        return new Cuestionario(20001L, estado, activacion, inicio, null, inicio,
                accesos, 5, 604800, 7200, hash("PRUEBA12"), evaluacion, candidato);
    }

    private Bloque_cuestionario bloque(long id, int orden, long inicio, long factor,
                                       Competencia competencia) {
        Bloque_cuestionario b = new Bloque_cuestionario(id, orden, 2, false);
        for (int i = 0; i < 2; i++) {
            long preguntaId = inicio + i;
            Pregunta p = new Pregunta(preguntaId, "P" + preguntaId, "¿Pregunta " + preguntaId + "?",
                    new Factor(factor, "FACTOR", competencia));
            p.agregarPonderacion(new Ponderacion_respuesta(new Item_respuesta(1L, 1,"SÍ"), 10d));
            p.agregarPonderacion(new Ponderacion_respuesta(new Item_respuesta(2L, 2,"NO"), 0d));
            b.agregarPreguntaPersistida(new Pregunta_por_cuestionario(preguntaId, b, p, i + 1, false));
        }
        return b;
    }

    @BeforeEach
    void preparar() {
        dao = mock(CuestionarioDAO.class);
        bloqueDAO = mock(BloqueCuestionarioDAO.class);
        preguntaCuestionarioDAO = mock(PreguntaPorCuestionarioDAO.class);
        resultadoDAO = mock(ResultadoCompetenciaDAO.class);
        gestor = new GestorCuestionario(dao, bloqueDAO, preguntaCuestionarioDAO, resultadoDAO, "INSTRUCCIONES", RELOJ);
        cuestionario = crear(Enum_estado_cuestionario.ACTIVO, 0, AHORA.minusHours(2), null);
        Competencia java = new Competencia(10L, "JAVA") {};
        Competencia equipo = new Competencia(11L, "EQUIPO") {};
        bloques = List.of(bloque(1L,1,1L,101L,java), bloque(2L,2,3L,102L,java),
                bloque(3L,3,5L,103L,equipo));
        when(dao.buscarPorDocumento("DNI", "30222333")).thenReturn(cuestionario);
        when(dao.buscarPorId(20001L)).thenReturn(cuestionario);
        when(bloqueDAO.buscarBloques(20001L)).thenReturn(bloques);
    }

    private EntregaBloqueDTO entrega(int numero, long primera, long segunda) {
        long comienzo = (numero - 1) * 2L + 1;
        return new EntregaBloqueDTO(numero, List.of(
                new RespuestaCuestionarioDTO(comienzo, primera),
                new RespuestaCuestionarioDTO(comienzo + 1, segunda)));
    }

    @Test
    void documentoSinTipoInformaSeleccionYNoConsultaDAO() {
        for (String tipo : new String[]{null, "", "  "}) {
            var e = assertThrows(IllegalArgumentException.class,
                    () -> gestor.autenticar(new IngresoCuestionarioDTO(tipo, "30222333", "PRUEBA12")));
            assertEquals("Seleccionar tipo documento", e.getMessage());
        }
        verify(dao, never()).buscarPorDocumento(any(), any());
    }

    @Test
    void permiteIngresoConClaveDelCu25YCuentasAcceso() {
        assertThrows(SecurityException.class, () -> gestor.autenticar(
                new IngresoCuestionarioDTO("DNI", "30222333", "FALSA123")));
        assertEquals(0, cuestionario.getCantidad_accesos());
        gestor.autenticar(new IngresoCuestionarioDTO("dni", "30222333", "prueba12"));
        assertEquals(1, cuestionario.getCantidad_accesos());
        verify(dao).actualizar(cuestionario);
    }

    @Test
    void bloqueIncompletoNoSeGuarda() {
        cuestionario.registrarAcceso(AHORA);
        gestor.iniciar(20001L, 1);
        assertThrows(IllegalArgumentException.class, () -> gestor.enviarBloque(20001L, 1,
                new EntregaBloqueDTO(1, List.of(new RespuestaCuestionarioDTO(1L,1L)))));
        verify(bloqueDAO, never()).cerrar(any());
        verify(preguntaCuestionarioDAO, never()).guardarRespuestas(any());
    }

    @Test
    void rechazaOpcionQueNoPerteneceAPreguntaSinGuardarNada() {
        cuestionario.registrarAcceso(AHORA);
        gestor.iniciar(20001L, 1);
        assertThrows(IllegalArgumentException.class, () -> gestor.enviarBloque(20001L, 1, entrega(1,1,999)));
        assertFalse(bloques.getFirst().getPreguntas().getFirst().isCompleta());
        verify(bloqueDAO, never()).cerrar(any());
        verify(preguntaCuestionarioDAO, never()).guardarRespuestas(any());
    }

    @Test
    void recuperaBorradorSinCerrarBloque() {
        cuestionario.registrarAcceso(AHORA);
        gestor.iniciar(20001L, 1);
        var borrador = new EntregaBloqueDTO(1, List.of(new RespuestaCuestionarioDTO(1L,1L)));
        var estado = gestor.guardarBorrador(20001L, 1, borrador);
        assertEquals(1L, estado.bloque().preguntas().getFirst().respuestaGuardada());
        assertFalse(bloques.getFirst().isCompleto());
        verify(preguntaCuestionarioDAO).guardarBorrador(bloques.getFirst());
        verify(bloqueDAO, never()).cerrar(any());
    }

    @Test
    void noPermiteVolverAUnBloqueCompleto() {
        cuestionario.registrarAcceso(AHORA);
        gestor.iniciar(20001L, 1);
        gestor.enviarBloque(20001L, 1, entrega(1, 1, 2));
        assertThrows(IllegalArgumentException.class, () -> gestor.enviarBloque(20001L,1, entrega(1,2,2)));
    }

    @Test
    void calculaPromediosPorFactorYCompetenciaYFinaliza() {
        cuestionario.registrarAcceso(AHORA);
        gestor.iniciar(20001L,1);
        gestor.enviarBloque(20001L,1,entrega(1,1,2));  
        gestor.enviarBloque(20001L,1,entrega(2,1,1));  
        var fin = gestor.enviarBloque(20001L,1,entrega(3,1,1));  
        assertEquals("COMPLETO", fin.estado());
        assertNotNull(cuestionario.getFecha_fin());
        @SuppressWarnings("unchecked")
        org.mockito.ArgumentCaptor<List<Resultado_por_competencia>> captor =
                org.mockito.ArgumentCaptor.forClass(List.class);
        verify(resultadoDAO).guardarResultados(captor.capture());
        var totales = new HashMap<String, Double>();
        for (var r : captor.getValue()) totales.put(r.getCompetencia().getNombre(), r.getPuntaje_obtenido());
        assertEquals(Double.valueOf(7.5), totales.get("JAVA"));
        assertEquals(Double.valueOf(10), totales.get("EQUIPO"));
    }

    @Test
    void transicionaASinContestarPorPlazoDeActivacion() {
        cuestionario = crear(Enum_estado_cuestionario.ACTIVO,0,AHORA.minusDays(8),null);
        when(dao.buscarPorDocumento("DNI", "30222333")).thenReturn(cuestionario);
        gestor.autenticar(new IngresoCuestionarioDTO("DNI","30222333","PRUEBA12"));
        assertEquals(Enum_estado_cuestionario.SIN_CONTESTAR, cuestionario.getEstado_cuestionario());
        assertNotNull(cuestionario.getFecha_fin());
    }

    @Test
    void transicionaAIncompletoPorTiempoYPorMaximoDeAccesos() {
        cuestionario = crear(Enum_estado_cuestionario.EN_PROCESO,1,AHORA.minusDays(1),AHORA.minusHours(3));
        when(dao.buscarPorId(20001L)).thenReturn(cuestionario);
        assertEquals("INCOMPLETO", gestor.ver(20001L,1).estado());
        cuestionario = crear(Enum_estado_cuestionario.ACTIVO,5,AHORA.minusDays(1),null);
        when(dao.buscarPorDocumento("DNI", "30222333")).thenReturn(cuestionario);
        gestor.autenticar(new IngresoCuestionarioDTO("DNI","30222333","PRUEBA12"));
        assertEquals(Enum_estado_cuestionario.INCOMPLETO, cuestionario.getEstado_cuestionario());
    }
}
