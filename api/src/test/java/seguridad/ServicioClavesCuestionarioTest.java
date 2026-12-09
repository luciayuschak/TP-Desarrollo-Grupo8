package seguridad;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ServicioClavesCuestionarioTest {
    @Test
    void clavesGeneradasRespetanElFormato() {
        for (int i = 0; i < 100; i++) {
            assertTrue(ServicioClavesCuestionario.tieneFormatoValido(ServicioClavesCuestionario.generarClave()));
        }
        for (String clave : new String[]{null, "", "ABCDEFGH", "12345678", "a1234567", "A123456!", "A12345678"}) {
            assertFalse(ServicioClavesCuestionario.tieneFormatoValido(clave));
        }
    }

    @Test
    void verificaHashesNuevosYRechazaClavesIncorrectas() {
        String hash = ServicioClavesCuestionario.calcularHash("PRUEBA12");
        String segundoHash = ServicioClavesCuestionario.calcularHash("PRUEBA12");
        assertTrue(hash.startsWith("PBKDF2WithHmacSHA256:160000:"));
        assertNotEquals(hash, segundoHash);
        assertTrue(ServicioClavesCuestionario.verificarClave("PRUEBA12", hash));
        assertTrue(ServicioClavesCuestionario.verificarClave("PRUEBA12", segundoHash));
        assertFalse(ServicioClavesCuestionario.verificarClave("FALSA123", hash));
    }

    @Test
    void mantieneCompatibilidadConClavesHistoricas() {
        String hash = "PBKDF2WithHmacSHA256:160000:MTIzNDU2Nzg5MDEyMzQ1Ng==:hbLxtMhZIZJSWSknDTZla1a893nxU35riZlzM2T1204=";
        assertTrue(ServicioClavesCuestionario.verificarClave("PRUEBA12", hash));
    }

    @Test
    void rechazaHashesMalformados() {
        for (String hash : new String[]{null, "", "SHA256:160000:abc:def", "PBKDF2WithHmacSHA256:1:abc:def", "PBKDF2WithHmacSHA256:160000:!:!", "PBKDF2WithHmacSHA256:160000:YWJj:YWJj"}) {
            assertFalse(ServicioClavesCuestionario.verificarClave("PRUEBA12", hash));
        }
        assertFalse(ServicioClavesCuestionario.verificarClave(null, "x"));
    }
}
