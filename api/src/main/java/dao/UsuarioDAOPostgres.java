package dao;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import domain.Enum_tipo_documento;
import domain.Usuario;
import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public class UsuarioDAOPostgres implements UsuarioDAO {
    private final EntityManager em;

    public UsuarioDAOPostgres(EntityManager em) { this.em = em; }

    @Override
    public Optional<Usuario> buscarPorDocumento(String tipoDocumento, String documento) {
        if (tipoDocumento == null || documento == null) return Optional.empty();
        Enum_tipo_documento tipo;
        try { tipo = Enum_tipo_documento.valueOf(tipoDocumento); }
        catch (IllegalArgumentException e) { return Optional.empty(); }
        return em.createQuery("from UsuarioRegistro u where u.tipoDocumento = :tipo and u.documento = :documento", UsuarioRegistro.class)
                .setParameter("tipo", tipo).setParameter("documento", documento)
                .getResultList().stream().findFirst().map(UsuarioRegistro::dominio);
    }
}
