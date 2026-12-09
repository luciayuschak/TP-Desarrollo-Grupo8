package gestores;

import dao.CompetenciaDAO;
import domain.Competencia;
import dto.AltaCompetenciaDTO;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GestorCompetenciaTest {
    private CompetenciaDAO dao;
    private GestorCompetencia gestor;

    @BeforeEach
    void preparar() {
        dao = mock(CompetenciaDAO.class);
        gestor = new GestorCompetencia(dao);
    }

    @Test
    void registraYNormaliza() {
        var dto = gestor.darDeAlta(new AltaCompetenciaDTO(130L, " programación ", " desarrollo java "));
        assertEquals(130L, dto.codigo());
        assertEquals("PROGRAMACIÓN", dto.nombre());
        assertEquals("DESARROLLO JAVA", dto.descripcion());
        var captor = ArgumentCaptor.forClass(Competencia.class);
        var orden = inOrder(dao);
        orden.verify(dao).existeCodigoCompetencia(130L);
        orden.verify(dao).existeNombreCompetencia("PROGRAMACIÓN");
        orden.verify(dao).guardarCompetencia(captor.capture());
        assertEquals(dto.descripcion(), captor.getValue().getDescripcion());
    }

    @Test
    void informaTodasLasOmisiones() {
        var e = assertThrows(IllegalArgumentException.class,
                () -> gestor.darDeAlta(new AltaCompetenciaDTO(null, " ", null)));
        assertTrue(e.getMessage().contains("código"));
        assertTrue(e.getMessage().contains("nombre"));
        assertTrue(e.getMessage().contains("descripción"));
        verifyNoInteractions(dao);
    }

    @Test
    void rechazaSolicitudNula() {
        assertThrows(IllegalArgumentException.class, () -> gestor.darDeAlta(null));
        verifyNoInteractions(dao);
    }

    @Test
    void rechazaCodigoInvalidoYNombreExtenso() {
        for (long codigo : List.of(0L, -1L, 9007199254740992L)) {
            var e = assertThrows(IllegalArgumentException.class,
                    () -> gestor.darDeAlta(new AltaCompetenciaDTO(codigo, "A".repeat(151), "DESCRIPCION")));
            assertTrue(e.getMessage().contains("entero positivo"));
            assertTrue(e.getMessage().contains("150"));
        }
        verifyNoInteractions(dao);
    }

    @Test
    void informaAmbosDuplicadosSinGuardar() {
        when(dao.existeCodigoCompetencia(1L)).thenReturn(true);
        when(dao.existeNombreCompetencia("JAVA")).thenReturn(true);
        var e = assertThrows(IllegalStateException.class,
                () -> gestor.darDeAlta(new AltaCompetenciaDTO(1L, " java ", "DESCRIPCION")));
        assertTrue(e.getMessage().contains("código"));
        assertTrue(e.getMessage().contains("nombre"));
        verify(dao, never()).guardarCompetencia(any());
    }

    @Test
    void buscaPorContieneSinDistinguirMayusculas() {
        when(dao.listarActivas()).thenReturn(List.of(new Competencia(1L,"Programación Java","JAVA"),
                new Competencia(2L,"Trabajo en equipo","EQUIPO")));
        assertEquals(1, gestor.buscar(" java ").size());
        assertEquals(1L, gestor.buscar("JAVA").getFirst().codigo());
        assertEquals(2, gestor.buscar(null).size());
        assertEquals(2, gestor.buscar(" ").size());
        assertTrue(gestor.buscar("INEXISTENTE").isEmpty());
    }
    @Test
    void buscaSinAcentosPorFragmentosDeNombreOCodigo() {
        when(dao.listarActivas()).thenReturn(List.of(
                new Competencia(12L, "Programación Java", "JAVA"),
                new Competencia(123L, "Comunicación", "COMUNICACIÓN"),
                new Competencia(12556L, "Análisis de datos", "DATOS"),
                new Competencia(7L, "Trabajo en equipo", "EQUIPO")));
        assertEquals(List.of(12L), gestor.buscar("programacion").stream().map(c -> c.codigo()).toList());
        assertEquals(List.of(123L), gestor.buscar("CACIÓN").stream().map(c -> c.codigo()).toList());
        assertEquals(List.of(12556L), gestor.buscar("  analisis  ").stream().map(c -> c.codigo()).toList());
        assertEquals(List.of(12L, 123L, 12556L), gestor.buscar("12").stream().map(c -> c.codigo()).toList());
        assertEquals(List.of(12556L), gestor.buscar("556").stream().map(c -> c.codigo()).toList());
        assertEquals("Programación Java", gestor.buscar("programacion").getFirst().nombre());
    }

    @Test
    void aceptaLosLimitesDeCodigoYNombre() {
        String nombre = "A".repeat(150);
        for (long codigo : List.of(1L, 9007199254740991L)) {
            var resultado = gestor.darDeAlta(new AltaCompetenciaDTO(codigo, " " + nombre + " ", " D "));
            assertEquals(codigo, resultado.codigo());
            assertEquals(nombre, resultado.nombre());
            assertEquals("D", resultado.descripcion());
        }
        verify(dao, times(2)).guardarCompetencia(any(Competencia.class));
    }

    @Test
    void rechazaSoloCodigoDuplicadoAunqueElNombreSeaNuevo() {
        when(dao.existeCodigoCompetencia(8L)).thenReturn(true);
        var error = assertThrows(IllegalStateException.class,
                () -> gestor.darDeAlta(new AltaCompetenciaDTO(8L, "NUEVA", "D")));
        assertEquals("El código ya existe.", error.getMessage());
        verify(dao).existeNombreCompetencia("NUEVA");
        verify(dao, never()).guardarCompetencia(any());
    }

    @Test
    void rechazaSoloNombreDuplicadoAunqueElCodigoSeaNuevo() {
        when(dao.existeNombreCompetencia("JAVA")).thenReturn(true);
        var error = assertThrows(IllegalStateException.class,
                () -> gestor.darDeAlta(new AltaCompetenciaDTO(8L, " java ", "D")));
        assertEquals("El nombre de la competencia ya existe.", error.getMessage());
        verify(dao).existeCodigoCompetencia(8L);
        verify(dao, never()).guardarCompetencia(any());
    }

    @Test
    void devuelveListaVaciaCuandoNoHayCompetencias() {
        when(dao.listarActivas()).thenReturn(List.of());
        assertTrue(gestor.buscar(null).isEmpty());
        assertTrue(gestor.buscar("java").isEmpty());
        verify(dao, times(2)).listarActivas();
    }

    @Test
    void noInformaAltaExitosaSiFallaLaPersistencia() {
        var fallo = new IllegalStateException("Fallo de persistencia simulado");
        doThrow(fallo).when(dao).guardarCompetencia(any(Competencia.class));
        assertSame(fallo, assertThrows(IllegalStateException.class,
                () -> gestor.darDeAlta(new AltaCompetenciaDTO(8L, "JAVA", "D"))));
        verify(dao).guardarCompetencia(any(Competencia.class));
    }
}
