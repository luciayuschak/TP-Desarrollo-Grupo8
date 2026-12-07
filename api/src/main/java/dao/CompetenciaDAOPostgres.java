package dao;

import domain.Competencia;
import java.util.List;
import java.util.Optional;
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
                SELECT id_competencia, nombre, descripcion FROM competencia
                WHERE eliminada = FALSE ORDER BY nombre, id_competencia
                """, new MapSqlParameterSource(),
                (rs, i) -> new Competencia(rs.getLong("id_competencia"), rs.getString("nombre"), rs.getString("descripcion")));
    }
    @Override
    public Optional<Competencia> buscarActivaPorId(Long id) {
        return jdbc.query("""
                SELECT id_competencia, nombre, descripcion FROM competencia
                WHERE id_competencia = :id AND eliminada = FALSE
                """, new MapSqlParameterSource("id", id),
                (rs, i) -> new Competencia(rs.getLong("id_competencia"), rs.getString("nombre"), rs.getString("descripcion")))
                .stream().findFirst();
    }

    @Override
    public boolean existeCodigoCompetencia(Long codigo) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM competencia WHERE id_competencia = :codigo)",
                new MapSqlParameterSource("codigo", codigo), Boolean.class));
    }

    @Override
    public boolean existeNombreCompetencia(String nombre) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM competencia WHERE lower(btrim(nombre)) = lower(btrim(:nombre)))",
                new MapSqlParameterSource("nombre", nombre), Boolean.class));
    }

    @Override
    public void guardarCompetencia(Competencia competencia) {
        jdbc.update("LOCK TABLE competencia IN SHARE ROW EXCLUSIVE MODE", new MapSqlParameterSource());
        jdbc.update("INSERT INTO competencia(id_competencia, nombre, descripcion) VALUES (:codigo, :nombre, :descripcion)",
                new MapSqlParameterSource("codigo", competencia.getId_competencia())
                        .addValue("nombre", competencia.getNombre()).addValue("descripcion", competencia.getDescripcion()));
        jdbc.queryForObject("""
                SELECT setval(pg_get_serial_sequence('competencia', 'id_competencia')::regclass,
                    GREATEST(:codigo, (SELECT MAX(id_competencia) FROM competencia), COALESCE(pg_sequence_last_value(pg_get_serial_sequence('competencia', 'id_competencia')::regclass), 1)), true)
                """, new MapSqlParameterSource("codigo", competencia.getId_competencia()), Long.class);
    }
}
