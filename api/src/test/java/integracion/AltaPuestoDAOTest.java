package integracion;

import api.Aplicacion;
import dto.AltaPuestoDTO;
import gestores.GestorPuesto;
import java.math.BigDecimal;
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
@Transactional
class AltaPuestoDAOTest {
    @Autowired private JdbcTemplate jdbc;
    @Autowired private GestorPuesto gestor;

    @Test
    void persisteDatosYRelacionesDelPuesto() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        long empresa = jdbc.queryForObject("INSERT INTO empresa(nombre) VALUES (?) RETURNING id_empresa", Long.class, "EMPRESA " + sufijo);
        long competencia = jdbc.queryForObject("INSERT INTO competencia(nombre) VALUES (?) RETURNING id_competencia", Long.class, "COMP " + sufijo);
        int codigo = jdbc.queryForObject("SELECT COALESCE(MAX(codigo),0)+1 FROM puesto", Integer.class);
        var nombre = "ANALISTA " + sufijo;
        var creado = gestor.darDeAlta(new AltaPuestoDTO(codigo, nombre, "DESCRIPCIÓN", empresa,
                List.of(new AltaPuestoDTO.CaracteristicaDTO(competencia, new BigDecimal("7.50")))));
        assertEquals(codigo, creado.codigo());
        assertEquals("DESCRIPCIÓN", jdbc.queryForObject("SELECT descripcion FROM puesto WHERE codigo = ?", String.class, codigo));
        assertEquals(0, new BigDecimal("7.50").compareTo(jdbc.queryForObject(
                "SELECT ponderacion_competencia FROM caracteristica_puesto WHERE codigo_puesto = ? AND id_competencia = ?", BigDecimal.class, codigo, competencia)));
        assertTrue(gestor.listarPuestos().stream().anyMatch(p -> p.codigo().equals(codigo)));
    }
}
