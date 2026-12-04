package dao;

import domain.Competencia;
import java.util.List;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CompetenciaDAOPostgres implements CompetenciaDAO {
    private final NamedParameterJdbcTemplate jdbc;

    public CompetenciaDAOPostgres(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<String> listarNombresConFactoresActivos() {
        return jdbc.queryForList("""
                SELECT DISTINCT c.nombre FROM competencia c
                JOIN factor f ON f.id_competencia = c.id_competencia
                WHERE c.eliminada = FALSE AND f.eliminado = FALSE
                ORDER BY c.nombre
                """, new MapSqlParameterSource(), String.class);
    }

    @Override
    public List<Competencia> listarActivas() {
        return jdbc.query("""
                SELECT id_competencia, nombre FROM competencia
                WHERE eliminada = FALSE ORDER BY nombre, id_competencia
                """, new MapSqlParameterSource(),
                (rs, i) -> new Competencia(rs.getLong("id_competencia"), rs.getString("nombre")) {});
    }
}
