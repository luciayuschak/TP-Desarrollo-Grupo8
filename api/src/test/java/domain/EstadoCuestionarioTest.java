package domain;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import static domain.Enum_estado_cuestionario.*;
import static org.junit.jupiter.api.Assertions.*;

class EstadoCuestionarioTest {
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 9, 10, 0);

    private Cuestionario crear(Enum_estado_cuestionario estado, int accesos,
                              LocalDateTime activacion, LocalDateTime inicio) {
        return new Cuestionario(1L, estado, activacion, inicio, null, null,
                accesos, 2, 600, 300, null, null, null);
    }

    @Test
    void reconstruyeCadaEstadoPersistidoYSusPermisos() {
        for (var estado : Enum_estado_cuestionario.values()) {
            var q = crear(estado, 0, AHORA, AHORA);
            assertEquals(estado, q.getEstado_cuestionario());
            assertEquals(estado == ACTIVO || estado == EN_PROCESO, q.admiteAccesos());
            assertEquals(estado == ACTIVO, q.puedeIniciar());
            assertEquals(estado == EN_PROCESO, q.puedeResponder());
        }
    }

    @Test
    void cuestionarioNuevoComienzaActivo() {
        var q = new Cuestionario(new Evaluacion(), new Candidato(), "hash");
        assertEquals(ACTIVO, q.getEstado_cuestionario());
        assertTrue(q.puedeIniciar());
        assertNotNull(q.getFecha_activacion());
    }

    @Test
    void activoIniciaYCompletaSinCambiarFechasPrevias() {
        var q = crear(ACTIVO, 0, AHORA, null);
        q.registrarAcceso(AHORA.plusSeconds(10));
        assertEquals(1, q.getCantidad_accesos());
        assertEquals(AHORA.plusSeconds(10), q.getFecha_ultimo_ingreso());
        q.iniciar(AHORA.plusSeconds(20));
        assertEquals(EN_PROCESO, q.getEstado_cuestionario());
        assertEquals(AHORA.plusSeconds(20), q.getFecha_inicio());
        assertEquals(AHORA, q.getFecha_activacion());
        assertTrue(q.puedeResponder());
        q.cerrar(COMPLETO, AHORA.plusSeconds(30));
        assertEquals(COMPLETO, q.getEstado_cuestionario());
        assertEquals(AHORA.plusSeconds(30), q.getFecha_fin());
    }

    @Test
    void activoVenceSinContestarYNoConsumeAcceso() {
        var q = crear(ACTIVO, 0, AHORA.minusSeconds(601), null);
        q.registrarAcceso(AHORA);
        assertEquals(SIN_CONTESTAR, q.getEstado_cuestionario());
        assertEquals(0, q.getCantidad_accesos());
        assertNull(q.getFecha_ultimo_ingreso());
        assertEquals(AHORA, q.getFecha_fin());
    }

    @Test
    void iniciarActivoVencidoNoLoPasaAEnProceso() {
        var q = crear(ACTIVO, 1, AHORA.minusSeconds(601), null);
        q.iniciar(AHORA);
        assertEquals(SIN_CONTESTAR, q.getEstado_cuestionario());
        assertNull(q.getFecha_inicio());
    }

    @Test
    void enProcesoVenceIncompleto() {
        var q = crear(EN_PROCESO, 1, AHORA.minusMinutes(10), AHORA.minusSeconds(301));
        assertTrue(q.verificarVencimiento(AHORA));
        assertEquals(INCOMPLETO, q.getEstado_cuestionario());
        assertEquals(AHORA, q.getFecha_fin());
        assertFalse(q.puedeResponder());
    }

    @Test
    void permiteUltimoAccesoPeroCierraAlIntentarSuperarlo() {
        for (var estado : new Enum_estado_cuestionario[]{ACTIVO, EN_PROCESO}) {
            var q = crear(estado, 1, AHORA, AHORA);
            q.registrarAcceso(AHORA.plusSeconds(1));
            assertEquals(estado, q.getEstado_cuestionario());
            assertEquals(2, q.getCantidad_accesos());
            q.registrarAcceso(AHORA.plusSeconds(2));
            assertEquals(INCOMPLETO, q.getEstado_cuestionario());
            assertEquals(2, q.getCantidad_accesos());
            assertEquals(AHORA.plusSeconds(1), q.getFecha_ultimo_ingreso());
            assertEquals(AHORA.plusSeconds(2), q.getFecha_fin());
        }
    }

    @Test
    void vencimientoTienePrioridadSobreLimiteDeAccesos() {
        var q = crear(ACTIVO, 2, AHORA.minusSeconds(601), null);
        q.registrarAcceso(AHORA);
        assertEquals(SIN_CONTESTAR, q.getEstado_cuestionario());
    }

    @Test
    void conservaCriterioDeTiempoEnElLimiteExacto() {
        var q = crear(ACTIVO, 0, AHORA.minusSeconds(600), null);
        assertEquals(Long.valueOf(0), q.tiempoRestante(AHORA));
        assertFalse(q.verificarVencimiento(AHORA));
        assertTrue(q.verificarVencimiento(AHORA.plusSeconds(1)));
        assertNull(q.tiempoRestante(AHORA.plusSeconds(1)));
    }

    @Test
    void tiempoEnProcesoSeCuentaDesdeElInicio() {
        var q = crear(EN_PROCESO, 1, AHORA.minusSeconds(500), AHORA.minusSeconds(100));
        assertEquals(Long.valueOf(200), q.tiempoRestante(AHORA));
        assertFalse(q.verificarVencimiento(AHORA));
    }

    @Test
    void rechazaTransicionesInvalidasSinModificarEstado() {
        var activo = crear(ACTIVO, 0, AHORA, null);
        assertThrows(IllegalStateException.class, () -> activo.cerrar(COMPLETO, AHORA));
        assertThrows(IllegalArgumentException.class, () -> activo.cerrar(EN_PROCESO, AHORA));
        assertEquals(ACTIVO, activo.getEstado_cuestionario());
        assertNull(activo.getFecha_fin());
        var proceso = crear(EN_PROCESO, 1, AHORA, AHORA);
        assertThrows(IllegalStateException.class, () -> proceso.iniciar(AHORA));
        assertThrows(IllegalStateException.class, () -> proceso.cerrar(SIN_CONTESTAR, AHORA));
        assertEquals(EN_PROCESO, proceso.getEstado_cuestionario());
    }

    @Test
    void estadosTerminalesNoReabrenNiCambianFechaDeCierre() {
        for (var estado : new Enum_estado_cuestionario[]{COMPLETO, INCOMPLETO, SIN_CONTESTAR}) {
            var q = new Cuestionario(1L, estado, AHORA.minusMinutes(1), AHORA, null, 1);
            assertFalse(q.verificarVencimiento(AHORA.plusDays(1)));
            assertNull(q.tiempoRestante(AHORA));
            assertThrows(IllegalStateException.class, () -> q.registrarAcceso(AHORA.plusDays(1)));
            assertThrows(IllegalStateException.class, () -> q.iniciar(AHORA.plusDays(1)));
            assertThrows(IllegalStateException.class, () -> q.cerrar(COMPLETO, AHORA.plusDays(1)));
            assertEquals(estado, q.getEstado_cuestionario());
            assertEquals(AHORA, q.getFecha_fin());
            assertEquals(1, q.getCantidad_accesos());
        }
    }

    @Test
    void referenciaPorIdNoInventaUnEstado() {
        var q = new Cuestionario(42L);
        assertNull(q.getEstado_cuestionario());
        assertThrows(IllegalStateException.class, () -> q.registrarAcceso(AHORA));
    }
}
