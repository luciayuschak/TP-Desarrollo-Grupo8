package dao;

import domain.Empresa;
import java.util.Optional;
import java.util.List;

public interface EmpresaDAO {
    Optional<Empresa> buscarPorId(Long id);
    List<Empresa> listar();
}
