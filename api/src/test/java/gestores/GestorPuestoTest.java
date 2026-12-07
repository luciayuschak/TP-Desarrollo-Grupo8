package gestores;

import dao.CaracteristicaPuestoDAO;
import dao.CompetenciaDAO;
import dao.EmpresaDAO;
import dao.PuestoDAO;
import domain.Competencia;
import domain.Empresa;
import domain.Puesto;
import dto.AltaPuestoDTO;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GestorPuestoTest {
    private PuestoDAO puestos;
    private EmpresaDAO empresas;
    private CompetenciaDAO competencias;
    private CaracteristicaPuestoDAO caracteristicas;
    private GestorPuesto gestor;
    private final Competencia java = new Competencia(1L, "JAVA") {};
    private final Competencia equipo = new Competencia(2L, "EQUIPO") {};

    @BeforeEach
    void configurar() {
        puestos = mock(PuestoDAO.class);
        empresas = mock(EmpresaDAO.class);
        competencias = mock(CompetenciaDAO.class);
        caracteristicas = mock(CaracteristicaPuestoDAO.class);
        gestor = new GestorPuesto(puestos, empresas, competencias, caracteristicas);
    }

    private AltaPuestoDTO datos(List<AltaPuestoDTO.CaracteristicaDTO> items) {
        return new AltaPuestoDTO(123, " analista ", " Descripción del puesto ", 10L, items);
    }
    private AltaPuestoDTO.CaracteristicaDTO item(long id, String peso) {
        return new AltaPuestoDTO.CaracteristicaDTO(id, new BigDecimal(peso));
    }

    @Test
    void registraPuestoYCompetenciasNormalizandoDatos() {
        when(empresas.buscarPorId(10L)).thenReturn(Optional.of(new Empresa(10L, "EMPRESA")));
        when(competencias.listarActivas()).thenReturn(List.of(java, equipo));
        var dto = gestor.darDeAlta(datos(List.of(item(1, "0"), item(2, "10"))));
        assertEquals("ANALISTA", dto.nombre());
        assertEquals("DESCRIPCIÓN DEL PUESTO", dto.descripcion());
        assertEquals(10L, dto.idEmpresa());
        assertEquals(2, dto.caracteristicas().size());
        assertEquals(0d, dto.caracteristicas().getFirst().ponderacion().doubleValue());
        assertEquals(10d, dto.caracteristicas().getLast().ponderacion().doubleValue());
        var captor = ArgumentCaptor.forClass(Puesto.class);
        verify(puestos).guardar(captor.capture());
        assertEquals(2, captor.getValue().getCaracteristicas().size());
        var orden = inOrder(puestos, caracteristicas);
        orden.verify(puestos).guardar(any());
        orden.verify(caracteristicas, times(2)).guardar(eq(123), any());
    }

    @Test
    void informaTodasLasOmisionesSinEscribir() {
        var e = assertThrows(IllegalArgumentException.class, () -> gestor.darDeAlta(new AltaPuestoDTO(null, "", null, null, List.of())));
        for (String campo : List.of("código", "nombre", "descripción", "empresa", "competencia"))
            assertTrue(e.getMessage().contains(campo));
        verifyNoInteractions(puestos, empresas, competencias, caracteristicas);
    }

    @Test
    void rechazaCompetenciasRepetidasYPonderacionFueraDeRango() {
        var e = assertThrows(IllegalArgumentException.class, () -> gestor.darDeAlta(datos(List.of(item(1, "11"), item(1, "-1")))));
        assertTrue(e.getMessage().contains("repetida"));
        assertTrue(e.getMessage().contains("entre 0 y 10"));
        verifyNoInteractions(puestos, empresas, competencias, caracteristicas);
    }

    @Test
    void rechazaCodigoYNombreDuplicados() {
        when(puestos.existeCodigo(123)).thenReturn(true);
        when(puestos.existeNombre("ANALISTA")).thenReturn(true);
        var e = assertThrows(IllegalStateException.class, () -> gestor.darDeAlta(datos(List.of(item(1, "5")))));
        assertTrue(e.getMessage().contains("código"));
        assertTrue(e.getMessage().contains("nombre"));
        verify(puestos, never()).guardar(any());
        verifyNoInteractions(caracteristicas);
    }

    @Test
    void rechazaEmpresaInexistente() {
        when(empresas.buscarPorId(10L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> gestor.darDeAlta(datos(List.of(item(1, "5")))));
        verify(puestos, never()).guardar(any());
    }

    @Test
    void rechazaCompetenciaInactivaSinGuardarParcialmente() {
        when(empresas.buscarPorId(10L)).thenReturn(Optional.of(new Empresa(10L, "EMPRESA")));
        when(competencias.listarActivas()).thenReturn(List.of(java));
        assertThrows(IllegalArgumentException.class, () -> gestor.darDeAlta(datos(List.of(item(1, "5"), item(2, "5")))));
        verify(puestos, never()).guardar(any());
        verifyNoInteractions(caracteristicas);
    }

    @Test
    void opcionesDeEmpresasYCompetencias() {
        when(empresas.listar()).thenReturn(List.of(new Empresa(10L, "EMPRESA")));
        when(competencias.listarActivas()).thenReturn(List.of(java));
        assertEquals(10L, gestor.listarOpciones().empresas().getFirst().id());
        assertEquals(1L, gestor.listarOpciones().competencias().getFirst().id());
    }
}
