package dao;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import domain.Puesto;
import java.util.List;

@Repository
@Transactional(readOnly = true)
public class PuestoDAOPostgres implements PuestoDAO {
    private final EntityManager em;

    public PuestoDAOPostgres(EntityManager em) { this.em = em; }

    @Override
    public List<Puesto> buscar(Integer codigo, String nombre, String empresa) {
        StringBuilder hql = new StringBuilder("select p from PuestoRegistro p join fetch p.empresa e where 1 = 1");
        if (codigo != null) hql.append(" and p.id = :codigo");
        if (nombre != null) hql.append(" and lower(p.nombre) = lower(:nombre)");
        if (empresa != null) hql.append(" and lower(e.nombre) = lower(:empresa)");
        var consulta = em.createQuery(hql + " order by p.nombre, p.id", PuestoRegistro.class);
        if (codigo != null) consulta.setParameter("codigo", codigo);
        if (nombre != null) consulta.setParameter("nombre", nombre);
        if (empresa != null) consulta.setParameter("empresa", empresa);
        return consulta.getResultList().stream().map(PuestoRegistro::dominio).toList();
    }

    @Override
    public List<Puesto> listarOpciones() { return buscar(null, null, null); }
}
