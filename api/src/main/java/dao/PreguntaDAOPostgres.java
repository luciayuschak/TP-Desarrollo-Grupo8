package dao;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import domain.Item_respuesta;
import domain.Ponderacion_respuesta;
import domain.Pregunta;
import domain.Tipo_respuesta;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
@Transactional(readOnly = true)
public class PreguntaDAOPostgres implements PreguntaDAO {
    private final EntityManager em;

    public PreguntaDAOPostgres(EntityManager em) { this.em = em; }

    private static final String ACTIVAS = """
            select p from PreguntaRegistro p join fetch p.factor f join fetch f.competencia c
            where not p.eliminada and not f.eliminado and not c.eliminada
            """;

    @Override
    public List<Pregunta> buscar(String competencia, String factor, String nombrePregunta) {
        StringBuilder hql = new StringBuilder(ACTIVAS);
        if (competencia != null) hql.append(" and locate(lower(:competencia), lower(c.nombre)) > 0");
        if (factor != null) hql.append(" and locate(lower(:factor), lower(f.nombre)) > 0");
        if (nombrePregunta != null) hql.append(" and locate(lower(:nombre), lower(p.nombre)) > 0");
        var consulta = em.createQuery(hql + " order by c.nombre, f.nombre, p.nombre, p.id", PreguntaRegistro.class);
        if (competencia != null) consulta.setParameter("competencia", competencia);
        if (factor != null) consulta.setParameter("factor", factor);
        if (nombrePregunta != null) consulta.setParameter("nombre", nombrePregunta);
        return consulta.getResultList().stream().map(PreguntaRegistro::resumen).toList();
    }

    @Override
    public boolean existeNombreEnFactor(Long idFactor, String nombrePregunta) {
        return existe(idFactor, nombrePregunta, "nombre");
    }

    @Override
    public boolean existeTextoEnFactor(Long idFactor, String textoPregunta) {
        return existe(idFactor, textoPregunta, "texto");
    }

    private boolean existe(Long idFactor, String valor, String atributo) {
        return em.createQuery("select count(p) from PreguntaRegistro p where p.factor.id = :factor and not p.eliminada and lower(trim(p." + atributo + ")) = lower(trim(:valor))", Long.class)
                .setParameter("factor", idFactor).setParameter("valor", valor).getSingleResult() > 0;
    }

    @Override
    public List<Pregunta> buscarPreguntasActivasDelPuesto(Integer codigoPuesto) {
        var registros = em.createQuery(ACTIVAS + """
                and exists (select cp.idCompetencia from CaracteristicaRegistro cp
                            where cp.codigoPuesto = :puesto and cp.idCompetencia = c.id)
                order by c.nombre, f.nombre, p.id
                """, PreguntaRegistro.class).setParameter("puesto", codigoPuesto).getResultList();
        if (registros.isEmpty()) return List.of();
        var idsTipos = registros.stream().map(p -> p.getIdTipo()).distinct().toList();
        var idsPreguntas = registros.stream().map(PreguntaRegistro::getId).toList();
        var tipos = em.createQuery("from TipoRespuestaRegistro t where t.id in :ids", TipoRespuestaRegistro.class)
                .setParameter("ids", idsTipos).getResultList();
        Map<Long, List<Item_respuesta>> items = new HashMap<>();
        for (var i : em.createQuery("from ItemRespuestaRegistro i where i.tipo.id in :ids order by i.orden, i.id", ItemRespuestaRegistro.class)
                .setParameter("ids", idsTipos).getResultList()) {
            items.computeIfAbsent(i.getIdTipo(), k -> new ArrayList<>()).add(i.dominio());
        }
        Map<Long, Tipo_respuesta> tiposDominio = new HashMap<>();
        for (var t : tipos) tiposDominio.put(t.getId(), t.dominio(items.getOrDefault(t.getId(), List.of())));
        Map<Long, List<Ponderacion_respuesta>> pesos = new HashMap<>();
        for (var w : em.createQuery("select w from PonderacionRegistro w join fetch w.item i where w.idPregunta in :ids order by w.idPregunta, i.orden, i.id", PonderacionRegistro.class)
                .setParameter("ids", idsPreguntas).getResultList()) {
            pesos.computeIfAbsent(w.getIdPregunta(), k -> new ArrayList<>()).add(w.dominio());
        }
        return registros.stream().map(p -> p.dominio(tiposDominio.get(p.getIdTipo()), pesos.getOrDefault(p.getId(), List.of()))).toList();
    }

    @Override
    @Transactional
    public Pregunta guardar(Pregunta pregunta) {
        var registro = new PreguntaRegistro(pregunta,
                em.find(FactorRegistro.class, pregunta.getFactor().getId_factor()),
                em.find(TipoRespuestaRegistro.class, pregunta.getTipo_respuesta().getId_tipo_respuesta()));
        try {
            em.persist(registro);
            em.flush();
        } catch (RuntimeException error) {
            for (Throwable causa = error; causa != null; causa = causa.getCause()) {
                if (causa instanceof java.sql.SQLException sql && "23505".equals(sql.getSQLState()))
                    throw new org.springframework.dao.DuplicateKeyException("Pregunta duplicada", error);
            }
            throw error;
        }
        pregunta.setId_pregunta(registro.getId());
        return pregunta;
    }
}
