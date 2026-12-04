package gestores;

import dao.DirectorioConsultores;
import dto.IngresoConsultorDTO;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class GestorAutenticacion {
    private final DirectorioConsultores directorio;

    public GestorAutenticacion(DirectorioConsultores directorio) {
        this.directorio = directorio;
    }

    public String autenticarConsultor(IngresoConsultorDTO ingreso) {
        if (ingreso == null || ingreso.usuario() == null || ingreso.contrasena() == null)
            throw credencialesInvalidas();
        String usuario = ingreso.usuario().strip().toUpperCase(Locale.ROOT);
        String contrasena = ingreso.contrasena();
        if (usuario.isEmpty() || usuario.length() > 15 || contrasena.isEmpty() || contrasena.length() > 20)
            throw credencialesInvalidas();
        if (!directorio.autenticar(usuario, contrasena)) throw credencialesInvalidas();
        return usuario;
    }

    private SecurityException credencialesInvalidas() {
        return new SecurityException("El usuario o la contraseña no son válidos");
    }
}
