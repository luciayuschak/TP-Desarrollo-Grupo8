package gestores;

import dao.CandidatoDAO;
import domain.Candidato;
import domain.Enum_tipo_documento;
import domain.Usuario;
import dto.ResultadoImportacionDTO;
import importacion.ControlImportacion;
import importacion.FilaCandidato;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class GestorCandidatosTest {
    private CandidatoDAO dao;
    private GestorCandidatos gestor;
    private ControlImportacion control;

    @BeforeEach void preparar() {
        dao = mock(CandidatoDAO.class);
        gestor = new GestorCandidatos(dao);
        control = new ControlImportacion();
        control.iniciar();
    }

    private FilaCandidato fila(int id, String nombre, String eliminado) {
        return new FilaCandidato(id + 1, List.of("" + id, "PEREZ", nombre, "40" + id, "DNI",
                "2000-01-01", "M", "ARGENTINA", "ana@example.com", "UNIVERSITARIA", eliminado));
    }

    private Candidato candidato(int id, String nombre, boolean eliminado) {
        return new Candidato(id, new Usuario(nombre, "PEREZ", "40" + id, Enum_tipo_documento.DNI),
                LocalDate.of(2000, 1, 1), 'M', "ARGENTINA", "ana@example.com", "UNIVERSITARIA", eliminado);
    }

    @Test void cuentaCreacionesCambiosYBajasSinContarIguales() {
        when(dao.buscarParaImportacion(1)).thenReturn(Optional.empty());
        when(dao.buscarParaImportacion(2)).thenReturn(Optional.of(candidato(2, "ANTERIOR", false)));
        when(dao.buscarParaImportacion(3)).thenReturn(Optional.of(candidato(3, "ANA", false)));
        when(dao.buscarParaImportacion(4)).thenReturn(Optional.of(candidato(4, "ANA", false)));
        when(dao.buscarParaImportacion(5)).thenReturn(Optional.empty());
        when(dao.buscarParaImportacion(6)).thenReturn(Optional.of(candidato(6, "ANA", true)));
        var r = gestor.importar(List.of(fila(1,"ANA","False"), fila(2,"ANA","False"), fila(3,"ANA","True"),
                fila(4,"ANA","False"), fila(5,"ANA","True"), fila(6,"ANA","True")), control);
        assertEquals(new ResultadoImportacionDTO(1,1,1), r);
        verify(dao).crear(argThat(c -> c.getNro_candidato() == 1));
        verify(dao).actualizar(argThat(c -> c.getNro_candidato() == 2));
        verify(dao).marcarEliminado(3);
        verify(dao, never()).marcarEliminado(6);
    }

    @Test void reactivaCandidatoEliminado() {
        when(dao.buscarParaImportacion(1)).thenReturn(Optional.of(candidato(1,"ANA",true)));
        assertEquals(new ResultadoImportacionDTO(0,1,0), gestor.importar(List.of(fila(1,"ANA","False")), control));
        verify(dao).actualizar(argThat(c -> !c.isEliminado()));
    }

    @Test void rechazaDuplicadosAntesDePersistir() {
        assertThrows(IllegalArgumentException.class, () -> gestor.importar(List.of(fila(1,"ANA","False"), fila(1,"OTRA","False")), control));
        verifyNoInteractions(dao);
    }

    @Test void rechazaDatosInvalidosAntesDePersistir() {
        var invalida = new FilaCandidato(3, List.of("2","PEREZ","ANA","402","DNI","2024-02-30","M","ARGENTINA","ana@example.com","UNIVERSITARIA","False"));
        assertThrows(IllegalArgumentException.class, () -> gestor.importar(List.of(fila(1,"ANA","False"), invalida), control));
        verifyNoInteractions(dao);
    }

    @Test void conflictoDeDocumentoInformaFila() {
        when(dao.buscarParaImportacion(1)).thenReturn(Optional.empty());
        doThrow(new DuplicateKeyException("conflicto")).when(dao).crear(any());
        var error = assertThrows(IllegalArgumentException.class, () -> gestor.importar(List.of(fila(1,"ANA","False")), control));
        assertTrue(error.getMessage().contains("Fila 2"));
    }

    @Test void cancelacionInterrumpeAntesDeConfirmar() {
        when(dao.buscarParaImportacion(1)).thenReturn(Optional.empty());
        doAnswer(invocacion -> { assertTrue(control.cancelar()); return null; }).when(dao).crear(any());
        assertThrows(IllegalArgumentException.class, () -> gestor.importar(List.of(fila(1,"ANA","False")), control));
        assertTrue(control.cancelar());
    }
}
