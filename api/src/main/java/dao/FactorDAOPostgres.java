package dao;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import domain.Factor;
import java.util.List;
import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public class FactorDAOPostgres implements FactorDAO {
    private final EntityManager em;

    public FactorDAOPostgres(EntityManager em) { this.em = em; }

    @Override
    public List<String> listarNombresActivos(String competencia) {
        String hql = "select distinct f.nombre from FactorRegistro f join f.competencia c where not c.eliminada and not f.eliminado";
        if (competencia != null) hql += " and locate(lower(:competencia), lower(c.nombre)) > 0";
        var consulta = em.createQuery(hql + " order by f.nombre", String.class);
        if (competencia != null) consulta.setParameter("competencia", competencia);
        return consulta.getResultList();
    }

    @Override
    public List<Factor> buscarPorCompetencia(Long idCompetencia) {
        return em.createQuery("""
                select f from FactorRegistro f join fetch f.competencia c
                where not f.eliminado and not c.eliminada and c.id = :id
                order by f.nombre, f.id
                """, FactorRegistro.class).setParameter("id", idCompetencia)
                .getResultList().stream().map(FactorRegistro::dominio).toList();
    }

    @Override
    public Optional<Factor> buscarPorId(Long idFactor) {
        return em.createQuery("""
                select f from FactorRegistro f join fetch f.competencia c
                where not f.eliminado and not c.eliminada and f.id = :id
                """, FactorRegistro.class).setParameter("id", idFactor)
                .getResultList().stream().findFirst().map(FactorRegistro::dominio);
    }
}
