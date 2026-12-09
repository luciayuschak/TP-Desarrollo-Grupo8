package gestores;

import dao.ItemRespuestaDAO;
import dao.TipoRespuestaDAO;
import domain.Item_respuesta;
import domain.Tipo_respuesta;
import dto.AltaOpcionRespuestaDTO;
import dto.AltaOpcionRespuestaDTO.Alternativa;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class GestorOpcionesRespuestaTest {
    private static class DaoSimulado implements TipoRespuestaDAO, ItemRespuestaDAO {
        final List<Tipo_respuesta> catalogo = new ArrayList<>(List.of(
                new Tipo_respuesta(1L, "SI_NO", "Binarias", List.of()),
                new Tipo_respuesta(2L, "FRECUÉNCIA 123", "Escala", List.of()),
                new Tipo_respuesta(3L, "FRECUENCIA 12556", "Otra escala", List.of())));
        final List<Item_respuesta> guardadas = new ArrayList<>();
        Tipo_respuesta creada;
        int altas;
        @Override public List<Tipo_respuesta> listar() { return catalogo; }
        @Override public boolean existeNombreTipoRespuesta(String nombre) {
            return catalogo.stream().anyMatch(t -> t.getNombre().strip().equalsIgnoreCase(nombre));
        }
        @Override public Long guardarTipoRespuesta(Tipo_respuesta tipo) { creada = tipo; altas++; return 4L; }
        @Override public Optional<Tipo_respuesta> buscarTipoPorId(Long id) {
            return Optional.of(new Tipo_respuesta(id, creada.getNombre(), creada.getDescripcion(), guardadas));
        }
        @Override public List<Item_respuesta> buscarPorTipo(Long id) { return guardadas; }
        @Override public void guardarItemRespuesta(Long id, Item_respuesta item) {
            assertEquals(4L, id);
            guardadas.add(new Item_respuesta(10L + guardadas.size(), item.getOrden_visualizacion(), item.getDescripcion()));
        }
    }

    private final DaoSimulado dao = new DaoSimulado();
    private final GestorOpcionesRespuesta gestor = new GestorOpcionesRespuesta(dao, dao);

    private static Alternativa alternativa(int orden, String descripcion) {
        return new Alternativa(BigDecimal.valueOf(orden), descripcion);
    }

    private AltaOpcionRespuestaDTO datos(Alternativa... alternativas) {
        return new AltaOpcionRespuestaDTO("  escala nueva  ", "  descripción  ", Arrays.asList(alternativas));
    }

    @Test void buscarVacioDevuelveTodas() {
        assertEquals(3, gestor.buscar("").size());
        assertEquals(3, gestor.buscar(null).size());
    }
    @Test void buscarParcialSinTildesNiMayusculas() {
        assertEquals(2, gestor.buscar(" frecuencia ").size());
        assertEquals(2, gestor.buscar("12").size());
        assertEquals("Escala", gestor.buscar("123").getFirst().descripcion());
        assertTrue(gestor.buscar("sin coincidencias").isEmpty());
    }
    @Test void creaAlternativasOrdenadasConIdentificadoresGenerados() {
        var creada = gestor.darDeAlta(datos(alternativa(2, "  nunca  "), alternativa(1, "sí")));
        assertEquals(4L, creada.id());
        assertEquals("ESCALA NUEVA", creada.nombre());
        assertEquals("DESCRIPCIÓN", creada.descripcion());
        assertEquals(List.of(1, 2), creada.opciones().stream().map(dto.ItemRespuestaDTO::orden).toList());
        assertEquals(List.of("SÍ", "NUNCA"), creada.opciones().stream().map(dto.ItemRespuestaDTO::descripcion).toList());
        assertEquals(List.of(10L, 11L), creada.opciones().stream().map(dto.ItemRespuestaDTO::id).toList());
        assertEquals(1, dao.altas);
    }
    @Test void informaTodasLasOmisionesSinGuardar() {
        var error = assertThrows(IllegalArgumentException.class, () -> gestor.darDeAlta(
                new AltaOpcionRespuestaDTO(" ", null, List.of(new Alternativa(null, ""), alternativa(2, " ")))));
        assertTrue(error.getMessage().contains("Ingresar nombre"));
        assertTrue(error.getMessage().contains("Ingresar descripción"));
        assertTrue(error.getMessage().contains("Fila 1: ingresar orden"));
        assertTrue(error.getMessage().contains("Fila 1: ingresar descripción"));
        assertTrue(error.getMessage().contains("Fila 2: ingresar descripción"));
        assertEquals(0, dao.altas);
    }
    @Test void rechazaDatosNulosYListaVacia() {
        assertThrows(IllegalArgumentException.class, () -> gestor.darDeAlta(null));
        assertThrows(IllegalArgumentException.class, () -> gestor.darDeAlta(datos()));
        assertThrows(IllegalArgumentException.class, () -> gestor.darDeAlta(datos((Alternativa) null)));
        assertEquals(0, dao.altas);
    }
    @Test void rechazaNombreDuplicado() {
        var error = assertThrows(IllegalStateException.class, () -> gestor.darDeAlta(
                new AltaOpcionRespuestaDTO(" si_no ", "D", List.of(alternativa(1, "SI"), alternativa(2, "NO")))));
        assertTrue(error.getMessage().contains("ya existe"));
        assertEquals(0, dao.altas);
    }
    @Test void rechazaOrdenesNoConsecutivos() {
        for (var ordenes : List.of(List.of(1,3), List.of(1,1), List.of(0,1), List.of(-1,2), List.of(2,3))) {
            var error = assertThrows(IllegalArgumentException.class, () -> gestor.darDeAlta(datos(
                    alternativa(ordenes.get(0), "A"), alternativa(ordenes.get(1), "B"))));
            assertTrue(error.getMessage().contains("consecutivo"));
        }
        assertEquals(0, dao.altas);
    }
    @Test void rechazaAlternativasDuplicadas() {
        var error = assertThrows(IllegalArgumentException.class, () -> gestor.darDeAlta(datos(
                alternativa(1, "Sí"), alternativa(2, "  SÍ  "))));
        assertTrue(error.getMessage().contains("más de una vez"));
        assertEquals(0, dao.altas);
    }
    @Test void validaLongitudesDelEsquema() {
        var error = assertThrows(IllegalArgumentException.class, () -> gestor.darDeAlta(new AltaOpcionRespuestaDTO(
                "X".repeat(121), "D", List.of(alternativa(1, "X".repeat(201))))));
        assertTrue(error.getMessage().contains("120 caracteres"));
        assertTrue(error.getMessage().contains("200 caracteres"));
        assertEquals(0, dao.altas);
    }
    @Test void exigeDosAlternativasParaMantenerCoherenciaConAuditoria() {
        assertThrows(IllegalArgumentException.class, () -> gestor.darDeAlta(datos(alternativa(1, "A"))));
        assertEquals(0, dao.altas);
    }
    @Test void rechazaOrdenFraccionarioYFueraDeRango() {
        for (String valor : List.of("1.5", "2147483648")) {
            assertThrows(IllegalArgumentException.class, () -> gestor.darDeAlta(datos(
                    new Alternativa(new BigDecimal(valor), "A"), alternativa(2, "B"))));
        }
        assertEquals(0, dao.altas);
    }
    @Test void aceptaLimites() {
        var creada = gestor.darDeAlta(new AltaOpcionRespuestaDTO("X".repeat(120), "D",
                List.of(alternativa(1, "A".repeat(200)), alternativa(2, "B"))));
        assertEquals(2, creada.opciones().size());
        assertEquals(200, creada.opciones().getFirst().descripcion().length());
    }
    @Test void informaFalloSiNoPuedeRecuperarLaOpcionCreada() {
        var tipos = org.mockito.Mockito.mock(TipoRespuestaDAO.class);
        var items = org.mockito.Mockito.mock(ItemRespuestaDAO.class);
        org.mockito.Mockito.when(tipos.guardarTipoRespuesta(org.mockito.ArgumentMatchers.any())).thenReturn(4L);
        org.mockito.Mockito.when(tipos.buscarTipoPorId(4L)).thenReturn(Optional.empty());
        var gestorSinRecuperacion = new GestorOpcionesRespuesta(tipos, items);
        var error = assertThrows(IllegalStateException.class, () -> gestorSinRecuperacion.darDeAlta(
                datos(alternativa(1, "A"), alternativa(2, "B"))));
        assertTrue(error.getMessage().contains("recuperar"));
    }

    @Test
    void rechazaListaNulaAntesDeConsultarLosDao() {
        var tipos = mock(TipoRespuestaDAO.class);
        var items = mock(ItemRespuestaDAO.class);
        var servicio = new GestorOpcionesRespuesta(tipos, items);
        var error = assertThrows(IllegalArgumentException.class, () -> servicio.darDeAlta(
                new AltaOpcionRespuestaDTO("ESCALA", "D", null)));
        assertEquals("Ingresar al menos dos alternativas.", error.getMessage());
        verifyNoInteractions(tipos, items);
    }

    @Test
    void rechazaNombreDuplicadoSinPersistirTipoNiAlternativas() {
        var tipos = mock(TipoRespuestaDAO.class);
        var items = mock(ItemRespuestaDAO.class);
        when(tipos.existeNombreTipoRespuesta("ESCALA NUEVA")).thenReturn(true);
        var servicio = new GestorOpcionesRespuesta(tipos, items);
        assertThrows(IllegalStateException.class, () -> servicio.darDeAlta(
                datos(alternativa(1, "A"), alternativa(2, "B"))));
        verify(tipos).existeNombreTipoRespuesta("ESCALA NUEVA");
        verifyNoMoreInteractions(tipos);
        verifyNoInteractions(items);
    }

    @Test
    void persistePrimeroElTipoYLuegoLasAlternativasOrdenadasAntesDeRecuperar() {
        var tipos = mock(TipoRespuestaDAO.class);
        var items = mock(ItemRespuestaDAO.class);
        var servicio = new GestorOpcionesRespuesta(tipos, items);
        when(tipos.guardarTipoRespuesta(any(Tipo_respuesta.class))).thenReturn(50L);
        when(tipos.buscarTipoPorId(50L)).thenReturn(Optional.of(new Tipo_respuesta(
                50L, "ESCALA NUEVA", "DESCRIPCIÓN", List.of(
                new Item_respuesta(90L, 1, "SÍ"), new Item_respuesta(91L, 2, "NO")))));

        var resultado = servicio.darDeAlta(datos(
                new Alternativa(new BigDecimal("2.00"), " no "),
                new Alternativa(new BigDecimal("1.0"), " sí ")));

        var tipo = ArgumentCaptor.forClass(Tipo_respuesta.class);
        var item = ArgumentCaptor.forClass(Item_respuesta.class);
        var pasos = inOrder(tipos, items);
        pasos.verify(tipos).existeNombreTipoRespuesta("ESCALA NUEVA");
        pasos.verify(tipos).guardarTipoRespuesta(tipo.capture());
        pasos.verify(items, times(2)).guardarItemRespuesta(eq(50L), item.capture());
        pasos.verify(tipos).buscarTipoPorId(50L);
        pasos.verifyNoMoreInteractions();
        assertEquals("ESCALA NUEVA", tipo.getValue().getNombre());
        assertEquals(List.of(1, 2), item.getAllValues().stream().map(Item_respuesta::getOrden_visualizacion).toList());
        assertEquals(List.of("SÍ", "NO"), item.getAllValues().stream().map(Item_respuesta::getDescripcion).toList());
        assertEquals(50L, resultado.id());
        assertEquals(List.of(90L, 91L), resultado.opciones().stream().map(dto.ItemRespuestaDTO::id).toList());
    }

    @Test
    void desempataBusquedaPorIdCuandoCoincideElNombreNormalizado() {
        var tipos = mock(TipoRespuestaDAO.class);
        var items = mock(ItemRespuestaDAO.class);
        when(tipos.listar()).thenReturn(List.of(
                new Tipo_respuesta(8L, "SÍ", "OCHO", List.of()),
                new Tipo_respuesta(2L, "Si", "DOS", List.of()),
                new Tipo_respuesta(4L, "NO", "CUATRO", List.of())));
        var resultado = new GestorOpcionesRespuesta(tipos, items).buscar(" si ");
        assertEquals(List.of(2L, 8L), resultado.stream().map(dto.OpcionRespuestaListadoDTO::id).toList());
        assertEquals("DOS", resultado.getFirst().descripcion());
        verify(tipos).listar();
        verifyNoInteractions(items);
    }

    @Test
    void interrumpeElAltaSiFallaLaPrimeraAlternativa() {
        var tipos = mock(TipoRespuestaDAO.class);
        var items = mock(ItemRespuestaDAO.class);
        var servicio = new GestorOpcionesRespuesta(tipos, items);
        when(tipos.guardarTipoRespuesta(any(Tipo_respuesta.class))).thenReturn(50L);
        var fallo = new IllegalStateException("Fallo de persistencia simulado");
        doThrow(fallo).when(items).guardarItemRespuesta(eq(50L), any(Item_respuesta.class));
        assertSame(fallo, assertThrows(IllegalStateException.class, () -> servicio.darDeAlta(
                datos(alternativa(1, "A"), alternativa(2, "B")))));
        verify(items, times(1)).guardarItemRespuesta(eq(50L), any(Item_respuesta.class));
        verify(tipos, never()).buscarTipoPorId(anyLong());
    }
}
