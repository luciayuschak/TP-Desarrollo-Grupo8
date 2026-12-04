package dao;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import domain.Item_respuesta;
import java.util.List;

@Repository
@Transactional(readOnly = true)
public class ItemRespuestaDAOPostgres implements ItemRespuestaDAO {
    private final EntityManager em;

    public ItemRespuestaDAOPostgres(EntityManager em) { this.em = em; }

    @Override
    public List<Item_respuesta> buscarPorTipo(Long idTipoRespuesta) {
        return em.createQuery("from ItemRespuestaRegistro i where i.tipo.id = :id order by i.orden, i.id", ItemRespuestaRegistro.class)
                .setParameter("id", idTipoRespuesta).getResultList().stream().map(ItemRespuestaRegistro::dominio).toList();
    }
}
