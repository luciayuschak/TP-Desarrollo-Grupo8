package dao;

import domain.Competencia;
import domain.Factor;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class FactorDAOPostgres implements FactorDAO {
    private static final String ACTIVOS = """
            SELECT f.id_factor, f.nombre AS factor, f.descripcion, f.nro_orden,
                   c.id_competencia, c.nombre AS competencia
            FROM factor f JOIN competencia c ON c.id_competencia = f.id_competencia
            WHERE f.eliminado = FALSE AND c.eliminada = FALSE
            """;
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
        return jdbc.query(ACTIVOS + " AND c.id_competencia = :idCompetencia ORDER BY f.nro_orden, f.id_factor",
                new MapSqlParameterSource("idCompetencia", idCompetencia), this::mapear);
    }

    @Override
    public Optional<Factor> buscarPorId(Long idFactor) {
        return jdbc.query(ACTIVOS + " AND f.id_factor = :idFactor",
                new MapSqlParameterSource("idFactor", idFactor), this::mapear).stream().findFirst();
    }

    @Override
    public List<Factor> listarActivos() {
        return jdbc.query(ACTIVOS + " ORDER BY f.nombre, f.id_factor", new MapSqlParameterSource(), this::mapear);
    }

    @Override
    public List<Integer> listarOrdenesOcupados(Long idCompetencia) {
        return jdbc.queryForList("SELECT nro_orden FROM factor WHERE id_competencia = :competencia ORDER BY nro_orden",
                new MapSqlParameterSource("competencia", idCompetencia), Integer.class);
    }

    @Override
    public boolean existeCodigo(Long codigo) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM factor WHERE id_factor = :codigo)",
                new MapSqlParameterSource("codigo", codigo), Boolean.class));
    }

    @Override
    public boolean existeNombre(String nombre) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM factor WHERE lower(btrim(nombre)) = lower(btrim(:nombre)))",
                new MapSqlParameterSource("nombre", nombre), Boolean.class));
    }

    @Override
    public boolean existeOrden(Long idCompetencia, Integer nroOrden) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM factor WHERE id_competencia = :competencia AND nro_orden = :orden)",
                new MapSqlParameterSource("competencia", idCompetencia).addValue("orden", nroOrden), Boolean.class));
    }

    @Override
    public void guardar(Factor factor) {
        jdbc.update("LOCK TABLE factor IN SHARE ROW EXCLUSIVE MODE", new MapSqlParameterSource());
        jdbc.update("""
                INSERT INTO factor(id_factor, id_competencia, nombre, descripcion, nro_orden)
                VALUES (:codigo, :competencia, :nombre, :descripcion, :orden)
                """, new MapSqlParameterSource("codigo", factor.getId_factor())
                .addValue("competencia", factor.getCompetencia().getId_competencia())
                .addValue("nombre", factor.getNombre()).addValue("descripcion", factor.getDescripcion())
                .addValue("orden", factor.getNro_orden()));
        jdbc.queryForObject("""
                SELECT setval(pg_get_serial_sequence('factor', 'id_factor')::regclass,
                    GREATEST(:codigo, (SELECT MAX(id_factor) FROM factor),
                        COALESCE(pg_sequence_last_value(pg_get_serial_sequence('factor', 'id_factor')::regclass), 1)), true)
                """, new MapSqlParameterSource("codigo", factor.getId_factor()), Long.class);
    }

    private Factor mapear(ResultSet rs, int i) throws SQLException {
        return new Factor(rs.getLong("id_factor"), rs.getString("factor"), rs.getString("descripcion"),
                new Competencia(rs.getLong("id_competencia"), rs.getString("competencia")), rs.getInt("nro_orden"));
    }
}
