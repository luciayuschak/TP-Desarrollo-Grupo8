package dao;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import domain.Caracteristica_puesto;
import java.util.List;

@Repository
@Transactional(readOnly = true)
public class CaracteristicaPuestoDAOPostgres implements CaracteristicaPuestoDAO {
    private final EntityManager em;

    public CaracteristicaPuestoDAOPostgres(EntityManager em) { this.em = em; }

    @Override
    public List<Caracteristica_puesto> buscarCaracteristicas(Integer codigoPuesto) {
        return em.createQuery("""
                select cp from CaracteristicaRegistro cp join fetch cp.competencia c
                where cp.codigoPuesto = :puesto order by c.nombre
                """, CaracteristicaRegistro.class).setParameter("puesto", codigoPuesto)
                .getResultList().stream().map(CaracteristicaRegistro::dominio).toList();
    }
}
