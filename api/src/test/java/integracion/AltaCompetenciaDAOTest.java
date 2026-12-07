package integracion;

import api.Aplicacion;
import dto.AltaCompetenciaDTO;
import gestores.GestorCompetencia;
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
@Transactional
class AltaCompetenciaDAOTest {
    @Autowired private JdbcTemplate jdbc;
    @Autowired private GestorCompetencia gestor;

    @Test
    void registraCodigoIngresadoYConsultaPorNombre() {
        long codigo = jdbc.queryForObject("SELECT COALESCE(MAX(id_competencia),0)+1 FROM competencia", Long.class);
        String nombre = "COMP " + UUID.randomUUID().toString().substring(0,8).toUpperCase();
        var creada = gestor.darDeAlta(new AltaCompetenciaDTO(codigo, nombre, " descripción " ));
        assertEquals(codigo, creada.codigo());
        assertEquals("DESCRIPCIÓN", jdbc.queryForObject("SELECT descripcion FROM competencia WHERE id_competencia = ?", String.class, codigo));
        assertEquals(codigo, gestor.buscar(nombre.toLowerCase()).getFirst().codigo());
        assertThrows(IllegalStateException.class, () -> gestor.darDeAlta(new AltaCompetenciaDTO(codigo, nombre, "OTRA")));
    }
}
