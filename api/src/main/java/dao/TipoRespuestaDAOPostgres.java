package dao;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import domain.Tipo_respuesta;
import java.util.List;
import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public class TipoRespuestaDAOPostgres implements TipoRespuestaDAO {
    private final EntityManager em;

    public TipoRespuestaDAOPostgres(EntityManager em) { this.em = em; }

    @Override
    public List<Tipo_respuesta> listar() {
        return em.createQuery("from TipoRespuestaRegistro t order by t.nombre, t.id", TipoRespuestaRegistro.class)
                .getResultList().stream().map(t -> t.dominio(List.of())).toList();
    }

    @Override
    public Optional<Tipo_respuesta> buscarTipoPorId(Long idTipoRespuesta) {
        if (idTipoRespuesta == null) return Optional.empty();
        var tipo = em.find(TipoRespuestaRegistro.class, idTipoRespuesta);
        if (tipo == null) return Optional.empty();
        var items = em.createQuery("from ItemRespuestaRegistro i where i.tipo.id = :id order by i.orden, i.id", ItemRespuestaRegistro.class)
                .setParameter("id", idTipoRespuesta).getResultList().stream().map(ItemRespuestaRegistro::dominio).toList();
        return Optional.of(tipo.dominio(items));
    }
}
