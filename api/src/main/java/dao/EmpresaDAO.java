package dao;

import domain.Empresa;
import java.util.Optional;

public interface EmpresaDAO {
    Optional<Empresa> buscarPorId(Long id);
}
