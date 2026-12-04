package dao;

import domain.Candidato;
import jakarta.persistence.EntityManager;
import org.springframework.transaction.annotation.Transactional;
import domain.Enum_tipo_documento;
import domain.Usuario;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@Transactional(readOnly = true)
public class CandidatoDAOPostgres implements CandidatoDAO {
    private final NamedParameterJdbcTemplate jdbc;

    private final EntityManager em;

    public CandidatoDAOPostgres(NamedParameterJdbcTemplate jdbc, EntityManager em) {
        this.jdbc = jdbc;
        this.em = em;
    }

    private static Candidato mapearCandidato(java.sql.ResultSet rs) throws java.sql.SQLException {
        var usuario = new Usuario(rs.getString("nombre"), rs.getString("apellido"),
                rs.getString("documento"), Enum_tipo_documento.valueOf(rs.getString("tipo_documento")));
        return new Candidato(rs.getInt("nro_candidato"), usuario);
    }

    @Override
    public List<Candidato> buscarCandidatos(String apellido, String nombre, Integer numero) {
        var hql = new StringBuilder("select c from CandidatoRegistro c join fetch c.usuario u where not c.eliminado");
        if (apellido != null && !apellido.isBlank()) hql.append(" and locate(:apellido, upper(u.apellido)) > 0");
        if (nombre != null && !nombre.isBlank()) hql.append(" and locate(:nombre, upper(u.nombre)) > 0");
        if (numero != null) hql.append(" and c.id = :numero");
        var consulta = em.createQuery(hql + " order by u.apellido, u.nombre, c.id", CandidatoRegistro.class);
        if (apellido != null && !apellido.isBlank()) consulta.setParameter("apellido", apellido.strip().toUpperCase(Locale.ROOT));
        if (nombre != null && !nombre.isBlank()) consulta.setParameter("nombre", nombre.strip().toUpperCase(Locale.ROOT));
        if (numero != null) consulta.setParameter("numero", numero);
        return consulta.getResultList().stream().map(CandidatoRegistro::dominio).toList();
    }

    @Override
    public List<Candidato> buscarPorNumeros(List<Integer> numeros) {
        if (numeros.isEmpty()) return List.of();
        return em.createQuery("""
                select c from CandidatoRegistro c join fetch c.usuario u
                where c.id in :numeros and not c.eliminado
                order by u.apellido, u.nombre, c.id
                """, CandidatoRegistro.class).setParameter("numeros", numeros)
                .getResultList().stream().map(CandidatoRegistro::dominio).toList();
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public List<Candidato> bloquearYBuscarCandidatos(List<Integer> numeros) {
        if (numeros.isEmpty()) return List.of();
        return jdbc.query("""
                SELECT c.nro_candidato, u.nombre, u.apellido, u.tipo_documento, u.documento
                FROM candidato c JOIN usuario_sistema u ON u.id_usuario = c.id_usuario
                WHERE c.nro_candidato IN (:numeros) AND NOT c.eliminado
                ORDER BY c.nro_candidato FOR UPDATE OF c
                """, new MapSqlParameterSource("numeros", numeros),
                (rs, fila) -> mapearCandidato(rs));
    }

    @Override
    public List<Candidato> buscarConCuestionarioEnEstados(List<Integer> numeros, List<domain.Enum_estado_cuestionario> estados) {
        if (numeros.isEmpty() || estados.isEmpty()) return List.of();
        return jdbc.query("""
                SELECT DISTINCT c.nro_candidato, u.nombre, u.apellido, u.tipo_documento, u.documento
                FROM candidato c JOIN usuario_sistema u ON u.id_usuario = c.id_usuario
                JOIN cuestionario q ON q.nro_candidato = c.nro_candidato
                WHERE c.nro_candidato IN (:numeros)
                  AND q.estado_cuestionario IN (:estados)
                ORDER BY u.apellido, u.nombre, c.nro_candidato
                """, new MapSqlParameterSource("numeros", numeros)
                        .addValue("estados", estados.stream().map(Enum::name).toList()),
                (rs, fila) -> mapearCandidato(rs));
    }

    @Override
    public Map<Integer, Integer> contarCandidatos(List<Integer> codigos) {
        if (codigos.isEmpty()) return Map.of();
        return aMapa(jdbc.query("""
                SELECT ev.codigo_puesto, COUNT(DISTINCT ec.nro_candidato) AS cantidad
                FROM evaluacion ev JOIN evaluacion_candidato ec ON ec.id_evaluacion = ev.id_evaluacion
                WHERE ev.codigo_puesto IN (:codigos)
                GROUP BY ev.codigo_puesto
                """, new MapSqlParameterSource("codigos", codigos),
                (rs, fila) -> Map.entry(rs.getInt("codigo_puesto"), rs.getInt("cantidad"))));
    }

    private static Map<Integer, Integer> aMapa(List<Map.Entry<Integer, Integer>> filas) {
        var mapa = new HashMap<Integer, Integer>();
        for (var fila : filas) mapa.put(fila.getKey(), fila.getValue());
        return mapa;
    }
}
