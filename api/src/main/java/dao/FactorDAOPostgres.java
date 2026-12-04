package dao;

import domain.Competencia;
import domain.Factor;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class FactorDAOPostgres implements FactorDAO {
    private final NamedParameterJdbcTemplate jdbc;

    public FactorDAOPostgres(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<String> listarNombresActivos(String competencia) {
        var parametros = new MapSqlParameterSource();
        var sql = new StringBuilder("""
                SELECT DISTINCT f.nombre FROM factor f
                JOIN competencia c ON c.id_competencia = f.id_competencia
                WHERE c.eliminada = FALSE AND f.eliminado = FALSE
                """);
        if (competencia != null) {
            sql.append(" AND strpos(lower(c.nombre), lower(:competencia)) > 0");
            parametros.addValue("competencia", competencia);
        }
        sql.append(" ORDER BY f.nombre");
        return jdbc.queryForList(sql.toString(), parametros, String.class);
    }

    @Override
    public List<Factor> buscarPorCompetencia(Long idCompetencia) {
        var parametros = new MapSqlParameterSource("idCompetencia", idCompetencia);
        return jdbc.query("""
                SELECT f.id_factor, f.nombre AS factor, c.id_competencia, c.nombre AS competencia
                FROM factor f JOIN competencia c ON c.id_competencia = f.id_competencia
                WHERE f.eliminado = FALSE AND c.eliminada = FALSE AND c.id_competencia = :idCompetencia
                ORDER BY f.nombre, f.id_factor
                """, parametros, (rs, i) -> new Factor(rs.getLong("id_factor"),
                        rs.getString("factor"), new Competencia(
                                rs.getLong("id_competencia"), rs.getString("competencia")) {}));
    }

    @Override
    public Optional<Factor> buscarPorId(Long idFactor) {
        return jdbc.query("""
                SELECT f.id_factor, f.nombre AS factor, c.id_competencia, c.nombre AS competencia
                FROM factor f JOIN competencia c ON c.id_competencia = f.id_competencia
                WHERE f.id_factor = :idFactor AND f.eliminado = FALSE AND c.eliminada = FALSE
                """, new MapSqlParameterSource("idFactor", idFactor),
                (rs, i) -> new Factor(rs.getLong("id_factor"), rs.getString("factor"),
                        new Competencia(rs.getLong("id_competencia"), rs.getString("competencia")) {}))
                .stream().findFirst();
    }
}
