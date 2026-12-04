package gestores;

import dao.DirectorioConsultores;
import dto.IngresoConsultorDTO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GestorAutenticacionTest {
    private final DirectorioConsultores directorio = mock(DirectorioConsultores.class);
    private final GestorAutenticacion gestor = new GestorAutenticacion(directorio);

    @Test
    void normalizaUsuarioPeroNoModificaContrasena() {
        when(directorio.autenticar("CONSULTOR", "Abc123!")).thenReturn(true);
        assertEquals("CONSULTOR", gestor.autenticarConsultor(new IngresoConsultorDTO("consultor", "Abc123!")));
        verify(directorio).autenticar("CONSULTOR", "Abc123!");
    }

    @Test
    void rechazaCredencialesInvalidasConElMensajeDelEnunciado() {
        var error = assertThrows(SecurityException.class,
                () -> gestor.autenticarConsultor(new IngresoConsultorDTO("CONSULTOR", "incorrecta")));
        assertEquals("El usuario o la contraseña no son válidos", error.getMessage());
    }

    @Test
    void noConsultaLdapConDatosAusentesOLongitudesInvalidas() {
        assertThrows(SecurityException.class, () -> gestor.autenticarConsultor(null));
        assertThrows(SecurityException.class, () -> gestor.autenticarConsultor(new IngresoConsultorDTO("", "abc")));
        assertThrows(SecurityException.class, () -> gestor.autenticarConsultor(new IngresoConsultorDTO("a".repeat(16), "abc")));
        assertThrows(SecurityException.class, () -> gestor.autenticarConsultor(new IngresoConsultorDTO("CONSULTOR", "")));
        assertThrows(SecurityException.class, () -> gestor.autenticarConsultor(new IngresoConsultorDTO("CONSULTOR", "a".repeat(21))));
        verifyNoInteractions(directorio);
    }

    @Test
    void distingueDirectorioNoDisponibleDeCredencialesInvalidas() {
        when(directorio.autenticar("CONSULTOR", "abc")).thenThrow(new IllegalStateException("LDAP no disponible"));
        assertThrows(IllegalStateException.class, () -> gestor.autenticarConsultor(new IngresoConsultorDTO("CONSULTOR", "abc")));
    }
}
