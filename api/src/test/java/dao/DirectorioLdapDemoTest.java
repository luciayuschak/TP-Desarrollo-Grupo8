package dao;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DirectorioLdapDemoTest {
    @Test
    void autenticaMedianteUnBindLdapReal() throws Exception {
        try (var directorio = new DirectorioLdapDemo()) {
            assertTrue(directorio.autenticar("CONSULTOR", "Demo2026!"));
            assertFalse(directorio.autenticar("CONSULTOR", "demo2026!"));
            assertFalse(directorio.autenticar("INEXISTENTE", "Demo2026!"));
            assertFalse(directorio.autenticar("CONSULTOR", ""));
            assertFalse(directorio.autenticar("CONSULTOR,ou=consultores", "Demo2026!"));
        }
    }
}
