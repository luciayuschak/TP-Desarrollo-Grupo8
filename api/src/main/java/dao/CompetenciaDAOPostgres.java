package dao;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import domain.Competencia;
import java.util.List;

@Repository
@Transactional(readOnly = true)
public class CompetenciaDAOPostgres implements CompetenciaDAO {
    private final EntityManager em;

    public CompetenciaDAOPostgres(EntityManager em) { this.em = em; }

    @Override
    public List<String> listarNombresConFactoresActivos() {
        return em.createQuery("""
                select distinct c.nombre from FactorRegistro f join f.competencia c
                where not c.eliminada and not f.eliminado order by c.nombre
                """, String.class).getResultList();
    }

    @Override
    public List<Competencia> listarActivas() {
        return em.createQuery("from CompetenciaRegistro c where not c.eliminada order by c.nombre, c.id", CompetenciaRegistro.class)
                .getResultList().stream().map(CompetenciaRegistro::dominio).toList();
    }
}
