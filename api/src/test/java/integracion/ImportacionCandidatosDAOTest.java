package integracion;

import api.Aplicacion;
import dao.CandidatoDAO;
import dto.ResultadoImportacionDTO;
import gestores.GestorCandidatos;
import importacion.ControlImportacion;
import importacion.FilaCandidato;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "DAO_INTEGRACION", matches = "true")
@SpringBootTest(classes = Aplicacion.class, webEnvironment = SpringBootTest.WebEnvironment.NONE)
class ImportacionCandidatosDAOTest {
    @Autowired private GestorCandidatos gestor;
    @Autowired private CandidatoDAO dao;
    @Autowired private JdbcTemplate jdbc;

    private FilaCandidato fila(int numero, String documento, String nombre, boolean baja) {
        return new FilaCandidato(2, List.of("" + numero, "PRUEBA", nombre, documento, "PP", "2000-01-01",
                "M", "ARGENTINA", "prueba@example.com", "UNIVERSITARIA", Boolean.toString(baja)));
    }

    private ResultadoImportacionDTO importar(FilaCandidato... filas) {
        var control = new ControlImportacion();
        control.iniciar();
        return gestor.importar(List.of(filas), control);
    }

    private int siguienteNumero() {
        return jdbc.queryForObject("SELECT COALESCE(MAX(nro_candidato),0)+1 FROM candidato", Integer.class);
    }

    @Test @Transactional
    void altaActualizacionBajaYReactivacion() {
        int numero = siguienteNumero();
        String documento = UUID.randomUUID().toString().replace("-", "").substring(0, 24).toUpperCase();
        assertEquals(new ResultadoImportacionDTO(1,0,0), importar(fila(numero, documento,"ANA",false)));
        assertEquals(new ResultadoImportacionDTO(0,0,0), importar(fila(numero, documento,"ANA",false)));
        jdbc.update("UPDATE candidato SET contacto = ? WHERE nro_candidato = ?", "0342-123456", numero);
        assertEquals(new ResultadoImportacionDTO(0,1,0), importar(fila(numero, documento,"JULIA",false)));
        assertEquals("0342-123456", dao.buscarParaImportacion(numero).orElseThrow().getContacto());
        assertEquals("JULIA", dao.buscarParaImportacion(numero).orElseThrow().getUsuario().getNombre());
        assertEquals(new ResultadoImportacionDTO(0,0,1), importar(fila(numero, documento,"JULIA",true)));
        assertTrue(dao.buscarCandidatos(null,null,numero).isEmpty());
        assertTrue(dao.buscarParaImportacion(numero).orElseThrow().isEliminado());
        assertEquals(new ResultadoImportacionDTO(0,1,0), importar(fila(numero, documento,"JULIA",false)));
        assertEquals(1, dao.buscarCandidatos(null,null,numero).size());
    }

    @Test
    void revierteTodaLaImportacionCuandoElSegundoDocumentoEsDuplicado() {
        int numero = siguienteNumero();
        String documento = UUID.randomUUID().toString().replace("-", "").substring(0, 24).toUpperCase();
        try {
            assertThrows(IllegalArgumentException.class, () -> importar(fila(numero, documento,"ANA",false),
                    fila(numero+1, documento,"JULIA",false)));
            assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM candidato WHERE nro_candidato IN (?,?)", Integer.class, numero, numero+1));
            assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM usuario_sistema WHERE tipo_documento='PP' AND documento=?", Integer.class, documento));
        } finally {
            jdbc.update("DELETE FROM candidato WHERE id_usuario IN (SELECT id_usuario FROM usuario_sistema WHERE tipo_documento='PP' AND documento=?)", documento);
            jdbc.update("DELETE FROM usuario_sistema WHERE tipo_documento='PP' AND documento=?", documento);
        }
    }
}
