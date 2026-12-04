package dao;

import domain.Usuario;
import java.util.Optional;

public interface UsuarioDAO {
    Optional<Usuario> buscarPorDocumento(String tipoDocumento, String documento);
}
