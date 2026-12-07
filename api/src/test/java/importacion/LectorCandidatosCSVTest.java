package importacion;

import java.io.StringReader;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LectorCandidatosCSVTest {
    private static final String CABECERA = "Nro candidato;Apellido;Nombre;Nro documento;Tipo documento;Fecha de nacimiento;Género;Nacionalidad;Email;Escolaridad;Eliminado\n";
    private final LectorCandidatosCSV lector = new LectorCandidatosCSV();

    @Test void interpretaBomComillasYSeparadores() throws Exception {
        var filas = lector.leer(new StringReader("\uFEFF" + CABECERA +
                "10;\"LOPEZ; PEREZ\";ANA;123;DNI;2000-01-01;M;ARGENTINA;ana@example.com;\"Título \"\"A\"\"\";False\r\n"));
        assertEquals(1, filas.size());
        assertEquals("LOPEZ; PEREZ", filas.getFirst().campos().get(1));
        assertEquals("Título \"A\"", filas.getFirst().campos().get(9));
        assertEquals(2, filas.getFirst().numeroFila());
    }

    @Test void rechazaEncabezadoIncorrecto() {
        assertThrows(IllegalArgumentException.class, () -> lector.leer(new StringReader(CABECERA.replace("Apellido", "Otro") + "10;;;;;;;;;;True")));
    }

    @Test void rechazaComillasAbiertas() {
        assertThrows(IllegalArgumentException.class, () -> lector.leer(new StringReader(CABECERA + "10;\"mal")));
    }

    @Test void rechazaArchivoSinDatos() {
        assertThrows(IllegalArgumentException.class, () -> lector.leer(new StringReader(CABECERA)));
    }
}
