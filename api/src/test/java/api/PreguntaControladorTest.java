package api;

import dao.CompetenciaDAO;
import dao.AuditoriaDAO;
import dao.FactorDAO;
import dao.ItemRespuestaDAO;
import dao.PonderacionRespuestaDAO;
import dao.PreguntaDAO;
import dao.TipoRespuestaDAO;
import domain.Competencia;
import domain.Factor;
import domain.Pregunta;
import gestores.GestorPreguntas;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PreguntaControladorTest {
    @Test
    void devuelveDatosDelListadoYOpciones() {
        PreguntaDAO dao = mock(PreguntaDAO.class);
        CompetenciaDAO competenciaDAO = mock(CompetenciaDAO.class);
        FactorDAO factorDAO = mock(FactorDAO.class);
        Competencia competencia = new Competencia(1L, "Java") {};
        when(dao.buscar("Java", null, null)).thenReturn(List.of(new Pregunta(3L,
                "¿Qué es checked?", new Factor(1L, "Sintaxis", competencia))));
        when(competenciaDAO.listarNombresConFactoresActivos()).thenReturn(List.of("Java"));
        when(factorDAO.listarNombresActivos("Java")).thenReturn(List.of("Sintaxis"));
        var controlador = new PreguntaControlador(new GestorPreguntas(dao, competenciaDAO, factorDAO, mock(TipoRespuestaDAO.class), mock(ItemRespuestaDAO.class), mock(PonderacionRespuestaDAO.class), mock(AuditoriaDAO.class)));
        assertEquals("Sintaxis", controlador.buscar("Java", null, null).getFirst().factor());
        assertEquals(List.of("Java"), controlador.opcionesCompetencias());
        assertEquals(List.of("Sintaxis"), controlador.opcionesFactores("Java"));
    }

    @Test
    void devuelve400ParaFiltrosVacios() {
        var controlador = new PreguntaControlador(new GestorPreguntas(mock(PreguntaDAO.class), mock(CompetenciaDAO.class), mock(FactorDAO.class), mock(TipoRespuestaDAO.class), mock(ItemRespuestaDAO.class), mock(PonderacionRespuestaDAO.class), mock(AuditoriaDAO.class)));
        var error = assertThrows(IllegalArgumentException.class,
                () -> controlador.buscar("", " ", null));
        assertEquals(HttpStatus.BAD_REQUEST, controlador.manejarFiltroInvalido(error).getStatusCode());
    }

    @Test
    void bajaUsaUsuarioDeSesionYNoDelCliente() {
        var gestor = mock(GestorPreguntas.class);
        var request = new org.springframework.mock.web.MockHttpServletRequest();
        request.getSession().setAttribute(SesionAutenticada.CONSULTOR, "CONSULTOR_REAL");
        when(gestor.eliminar(3L, "CONSULTOR_REAL")).thenReturn("Eliminada");
        assertEquals("Eliminada", new PreguntaControlador(gestor).eliminar(3L, request).get("mensaje"));
        verify(gestor).eliminar(3L, "CONSULTOR_REAL");
    }
}
