package gestores;

import dao.CompetenciaDAO;
import dao.FactorDAO;
import domain.Competencia;
import domain.Factor;
import dto.AltaFactorDTO;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GestorFactorTest {
    private FactorDAO factores;
    private CompetenciaDAO competencias;
    private GestorFactor gestor;
    private final Competencia java = new Competencia(1L, "Programación Java");
    private final Competencia equipo = new Competencia(2L, "Trabajo en equipo");

    @BeforeEach
    void preparar() {
        factores = mock(FactorDAO.class);
        competencias = mock(CompetenciaDAO.class);
        when(competencias.buscarActivaPorId(1L)).thenReturn(Optional.of(java));
        when(competencias.buscarActivaPorId(2L)).thenReturn(Optional.of(equipo));
        gestor = new GestorFactor(factores, competencias);
    }

    @Test
    void registraTodosLosDatosNormalizados() {
        var creado = gestor.darDeAlta(new AltaFactorDTO(17L, " sintáxis ", " descripción ", 1L, 3));
        assertEquals(17L, creado.codigo());
        assertEquals("SINTÁXIS", creado.nombre());
        assertEquals("DESCRIPCIÓN", creado.descripcion());
        assertEquals(1L, creado.idCompetencia());
        assertEquals(3, creado.nroOrden());
        var captor = ArgumentCaptor.forClass(Factor.class);
        var pasos = inOrder(factores);
        pasos.verify(factores).existeCodigo(17L);
        pasos.verify(factores).existeNombre("SINTÁXIS");
        pasos.verify(factores).existeOrden(1L, 3);
        pasos.verify(factores).guardar(captor.capture());
        assertEquals(java, captor.getValue().getCompetencia());
    }

    @Test
    void informaTodasLasOmisionesSinPersistir() {
        var e = assertThrows(IllegalArgumentException.class, () -> gestor.darDeAlta(null));
        for (String mensaje : List.of("código", "nombre", "descripción", "competencia", "orden"))
            assertTrue(e.getMessage().contains(mensaje));
        verifyNoInteractions(factores);
    }

    @Test
    void rechazaCompetenciaInexistenteYOrdenNoPositivo() {
        var e = assertThrows(IllegalArgumentException.class, () -> gestor.darDeAlta(new AltaFactorDTO(0L, "A".repeat(151), "D", 99L, 0)));
        for (String mensaje : List.of("positivo", "150", "competencia existente", "orden")) assertTrue(e.getMessage().contains(mensaje));
        verifyNoInteractions(factores);
    }

    @Test
    void informaLosTresDuplicados() {
        when(factores.existeCodigo(17L)).thenReturn(true);
        when(factores.existeNombre("SINTAXIS")).thenReturn(true);
        when(factores.existeOrden(1L, 2)).thenReturn(true);
        var e = assertThrows(IllegalStateException.class, () -> gestor.darDeAlta(new AltaFactorDTO(17L, "Sintaxis", "D", 1L, 2)));
        for (String mensaje : List.of("código", "nombre", "orden")) assertTrue(e.getMessage().contains(mensaje));
        verify(factores, never()).guardar(any());
    }

    @Test
    void ordenEsUnicoDentroDeCadaCompetencia() {
        when(factores.existeOrden(1L, 1)).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> gestor.darDeAlta(new AltaFactorDTO(17L,"PRUEBA", "D", 1L, 1)));
        assertEquals(1, gestor.darDeAlta(new AltaFactorDTO(17L,"PRUEBA", "D", 2L, 1)).nroOrden());
    }

    @Test
    void proponeOrdenLibreYSiguienteYConservaLosOcupados() {
        when(factores.listarOrdenesOcupados(1L)).thenReturn(List.of(1, 3));
        var ordenes = gestor.listarOrdenes(1L);
        assertEquals(List.of(2,4), ordenes.disponibles());
        assertEquals(List.of(1,3), ordenes.ocupados());
        assertEquals(List.of(1), gestor.listarOrdenes(2L).disponibles());
        assertThrows(IllegalArgumentException.class, () -> gestor.listarOrdenes(99L));
    }

    @Test
    void buscaPorContieneSinTildesYCombinaFiltrosOrdenandoPorNombre() {
        when(factores.listarActivos()).thenReturn(List.of(
                new Factor(1L, "Sintaxis", "D", java, 1), new Factor(2L,"Colecciones", "D", java, 2),
                new Factor(3L,"Comunicación", "D", equipo, 1)));
        assertEquals(List.of(2L, 1L), gestor.buscar("programacion", "").stream().map(f -> f.codigo()).toList());
        assertEquals(List.of(3L), gestor.buscar("equipo", "comunicacion").stream().map(f -> f.codigo()).toList());
        assertTrue(gestor.buscar("java", "comunicacion").isEmpty());
        assertEquals(List.of(2L, 3L, 1L), gestor.buscar(null, null).stream().map(f -> f.codigo()).toList());
    }

    @Test
    void listaCompetenciasAunqueTodaviaNoTenganFactores() {
        when(competencias.listarActivas()).thenReturn(List.of(java, equipo));
        assertEquals(List.of(1L,2L), gestor.listarCompetencias().stream().map(c -> c.id()).toList());
    }
    @Test
    void noDesbordaAlProponerOrdenCuandoExisteElMayorEntero() {
        when(factores.listarOrdenesOcupados(1L)).thenReturn(List.of(1, Integer.MAX_VALUE));
        var ordenes = gestor.listarOrdenes(1L);
        assertEquals(List.of(2, 3), ordenes.disponibles());
        assertEquals(List.of(1, Integer.MAX_VALUE), ordenes.ocupados());
        assertThrows(IllegalArgumentException.class, () -> gestor.listarOrdenes(null));
    }

    @Test
    void rechazaAltaSiLaCompetenciaDejaDeEstarDisponible() {
        when(competencias.buscarActivaPorId(1L)).thenReturn(Optional.of(java), Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> gestor.darDeAlta(new AltaFactorDTO(17L, "PRUEBA", "D", 1L, 2)));
        verify(factores, never()).guardar(any());
    }

    @Test
    void aceptaCodigoMaximoNombreDe150YOrdenPositivo() {
        String nombre = "A".repeat(150);
        var resultado = gestor.darDeAlta(new AltaFactorDTO(9007199254740991L,
                nombre, "D", 1L, Integer.MAX_VALUE));
        assertEquals(9007199254740991L, resultado.codigo());
        assertEquals(nombre, resultado.nombre());
        assertEquals("D", resultado.descripcion());
        assertEquals("Programación Java", resultado.competencia());
        assertEquals(Integer.MAX_VALUE, resultado.nroOrden());
        verify(factores).guardar(any(Factor.class));
    }

    @Test
    void rechazaNombreDuplicadoAunqueCodigoYOrdenEstenLibres() {
        when(factores.existeNombre("SINTAXIS")).thenReturn(true);
        var error = assertThrows(IllegalStateException.class, () -> gestor.darDeAlta(
                new AltaFactorDTO(17L, " sintaxis ", "D", 1L, 2)));
        assertEquals("El nombre del factor ya existe.", error.getMessage());
        verify(factores).existeCodigo(17L);
        verify(factores).existeOrden(1L, 2);
        verify(factores, never()).guardar(any());
    }

    @Test
    void rechazaDatosInvalidosEnSolicitudNoNula() {
        var error = assertThrows(IllegalArgumentException.class, () -> gestor.darDeAlta(
                new AltaFactorDTO(9007199254740992L, " ", " ", 1L, -1)));
        for (String mensaje : List.of("entero positivo", "nombre", "descripción", "orden"))
            assertTrue(error.getMessage().contains(mensaje));
        verifyNoInteractions(factores);
    }

    @Test
    void desempataPorCodigoCuandoLosNombresNormalizadosCoinciden() {
        when(factores.listarActivos()).thenReturn(List.of(
                new Factor(8L, "Ánalisis", "D8", java, 3),
                new Factor(3L, "analisis", "D3", java, 1),
                new Factor(5L, "Análisis", "D5", equipo, 2)));
        var resultado = gestor.buscar("", "ANALISIS");
        assertEquals(List.of(3L, 5L, 8L), resultado.stream().map(f -> f.codigo()).toList());
        assertEquals("D3", resultado.getFirst().descripcion());
        assertEquals(1L, resultado.getFirst().idCompetencia());
        assertEquals(1, resultado.getFirst().nroOrden());
    }

    @Test
    void propagaFalloDelDaoSinDevolverUnFactorCreado() {
        var fallo = new IllegalStateException("Fallo de persistencia simulado");
        doThrow(fallo).when(factores).guardar(any(Factor.class));
        assertSame(fallo, assertThrows(IllegalStateException.class, () -> gestor.darDeAlta(
                new AltaFactorDTO(17L, "SINTAXIS", "D", 1L, 2))));
        verify(factores).guardar(any(Factor.class));
    }
}
