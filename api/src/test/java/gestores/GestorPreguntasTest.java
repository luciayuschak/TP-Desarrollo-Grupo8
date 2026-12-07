package gestores;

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
import dto.BusquedaPreguntaDTO;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GestorPreguntasTest {
    private PreguntaDAO dao;
    private CompetenciaDAO competenciaDAO;
    private FactorDAO factorDAO;
    private TipoRespuestaDAO tipoRespuestaDAO;
    private ItemRespuestaDAO itemRespuestaDAO;
    private PonderacionRespuestaDAO ponderacionDAO;
    private GestorPreguntas gestor;

    @BeforeEach
    void preparar() {
        dao = mock(PreguntaDAO.class);
        competenciaDAO = mock(CompetenciaDAO.class);
        factorDAO = mock(FactorDAO.class);
        tipoRespuestaDAO = mock(TipoRespuestaDAO.class);
        itemRespuestaDAO = mock(ItemRespuestaDAO.class);
        ponderacionDAO = mock(PonderacionRespuestaDAO.class);
        gestor = new GestorPreguntas(dao, competenciaDAO, factorDAO, tipoRespuestaDAO, itemRespuestaDAO, ponderacionDAO, mock(AuditoriaDAO.class));
    }

    private static Pregunta pregunta() {
        Competencia competencia = new Competencia(1L, "Java") {};
        return new Pregunta(1L, "¿Qué es un Map?", new Factor(2L, "Colecciones", competencia));
    }

    @Test
    void rechazaBusquedaSinCriterios() {
        assertThrows(IllegalArgumentException.class,
                () -> gestor.buscar(new BusquedaPreguntaDTO(" ", "", null)));
        verifyNoInteractions(dao);
    }

    @Test
    void devuelveDtoDelGestorSinQueDaoConozcaDto() {
        when(dao.buscar(null, "Colecciones", null)).thenReturn(List.of(pregunta()));
        var encontrados = gestor.buscar(new BusquedaPreguntaDTO(null, " Colecciones ", null));
        assertEquals(1, encontrados.size());
        assertEquals(1L, encontrados.getFirst().idPregunta().longValue());
        assertEquals("Java", encontrados.getFirst().competencia());
        assertEquals("Colecciones", encontrados.getFirst().factor());
        assertEquals("¿Qué es un Map?", encontrados.getFirst().pregunta());
    }

    @Test
    void combinaFiltrosYConsultaOpciones() {
        when(competenciaDAO.listarNombresConFactoresActivos()).thenReturn(List.of("Java", "Python"));
        when(factorDAO.listarNombresActivos("Java")).thenReturn(List.of("Colecciones"));
        assertEquals(2, gestor.listarCompetencias().size());
        assertEquals(List.of("Colecciones"), gestor.listarFactores(" Java "));
        gestor.buscar(new BusquedaPreguntaDTO(" Java ", " Colecciones ", " Map "));
        verify(dao).buscar("Java", "Colecciones", "Map");
    }
}
