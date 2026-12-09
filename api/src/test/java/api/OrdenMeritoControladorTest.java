package api;

import dao.CandidatoDAO;
import dao.CaracteristicaPuestoDAO;
import dao.EvaluacionDAO;
import dao.PuestoDAO;
import dao.ResultadoCompetenciaDAO;
import gestores.GestorOrdenMerito;
import gestores.GestorDocumento;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrdenMeritoControladorTest {
    @Test
    void devuelve400ParaBusquedaSinFiltros() {
        var gestor = new GestorOrdenMerito(mock(PuestoDAO.class), mock(EvaluacionDAO.class), mock(CandidatoDAO.class), mock(CaracteristicaPuestoDAO.class), mock(ResultadoCompetenciaDAO.class), mock(dao.PreguntaPorCuestionarioDAO.class), new GestorDocumento(new documentos.Planilla_de_calculo(), new documentos.Orden_de_merito()));
        var controlador = new OrdenMeritoControlador(gestor);
        var excepcion = assertThrows(IllegalArgumentException.class,
                () -> controlador.buscarPuestos("", " ", null));
        assertEquals(HttpStatus.BAD_REQUEST, controlador.manejarSolicitudInvalida(excepcion).getStatusCode());
    }

    @Test
    void devuelve409CuandoNoHayEvaluaciones() {
        var controlador = new OrdenMeritoControlador(mock(GestorOrdenMerito.class));
        assertEquals(HttpStatus.CONFLICT,
                controlador.manejarEstadoInvalido(new IllegalStateException("Sin evaluaciones")).getStatusCode());
    }
}
