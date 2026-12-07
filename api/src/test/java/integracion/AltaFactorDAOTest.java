package integracion;

import api.Aplicacion;
import dto.AltaFactorDTO;
import gestores.GestorFactor;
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
class AltaFactorDAOTest {
    @Autowired private JdbcTemplate jdbc;
    @Autowired private GestorFactor gestor;

    @Test
    void guardaFactorConOrdenYCompetenciaYLoRecupera() {
        String sufijo = UUID.randomUUID().toString().substring(0,8).toUpperCase();
        long competencia = jdbc.queryForObject("INSERT INTO competencia(nombre) VALUES (?) RETURNING id_competencia", Long.class, "COMP " + sufijo);
        long codigo = jdbc.queryForObject("SELECT COALESCE(MAX(id_factor),0)+1 FROM factor", Long.class);
        var creado = gestor.darDeAlta(new AltaFactorDTO(codigo, "comunicación " + sufijo, " descripción ", competencia, 1));
        assertEquals(codigo, creado.codigo());
        assertEquals("DESCRIPCIÓN", jdbc.queryForObject("SELECT descripcion FROM factor WHERE id_factor = ?", String.class, codigo));
        assertEquals(competencia, jdbc.queryForObject("SELECT id_competencia FROM factor WHERE id_factor = ?", Long.class, codigo));
        assertEquals(1, jdbc.queryForObject("SELECT nro_orden FROM factor WHERE id_factor = ?", Integer.class, codigo));
        assertEquals(codigo, gestor.buscar("COMP " + sufijo, "comunicacion").getFirst().codigo());
        assertEquals(java.util.List.of(2), gestor.listarOrdenes(competencia).disponibles());
        assertThrows(IllegalStateException.class, () -> gestor.darDeAlta(new AltaFactorDTO(codigo+1, "OTRO " + sufijo, "D", competencia, 1)));
    }
}
