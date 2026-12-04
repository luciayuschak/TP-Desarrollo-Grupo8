package dao;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import domain.Empresa;
import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public class EmpresaDAOPostgres implements EmpresaDAO {
    private final EntityManager em;

    public EmpresaDAOPostgres(EntityManager em) { this.em = em; }

    @Override
    public Optional<Empresa> buscarPorId(Long id) {
        if (id == null) return Optional.empty();
        return Optional.ofNullable(em.find(EmpresaRegistro.class, id)).map(EmpresaRegistro::dominio);
    }
}
