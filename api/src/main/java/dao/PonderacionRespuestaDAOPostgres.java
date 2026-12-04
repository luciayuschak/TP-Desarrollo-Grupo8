package dao;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import domain.Pregunta;


@Repository
@Transactional(readOnly = true)
public class PonderacionRespuestaDAOPostgres implements PonderacionRespuestaDAO {
    private final EntityManager em;

    public PonderacionRespuestaDAOPostgres(EntityManager em) { this.em = em; }

    @Override
    @Transactional
    public void guardar(Pregunta pregunta) {
        for (var ponderacion : pregunta.getPonderacionRespuestas()) {
            em.persist(new PonderacionRegistro(pregunta.getId_pregunta(),
                    ponderacion.getItem_respuesta().getId_item_respuesta(), ponderacion.getValorExacto(),
                    em.getReference(ItemRespuestaRegistro.class, ponderacion.getItem_respuesta().getId_item_respuesta())));
        }
        em.flush();
    }
}
