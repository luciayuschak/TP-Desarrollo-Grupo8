package dao;

import domain.Tipo_respuesta;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class TipoRespuestaDAOPostgres implements TipoRespuestaDAO {
    private final NamedParameterJdbcTemplate jdbc;
    private final ItemRespuestaDAO items;
    public TipoRespuestaDAOPostgres(NamedParameterJdbcTemplate jdbc, ItemRespuestaDAO items) {
        this.jdbc = jdbc;
        this.items = items;
    }

    @Override
    public List<Tipo_respuesta> listar() {
        return jdbc.query("""
                SELECT id_tipo_respuesta, nombre, descripcion FROM tipo_respuesta
                ORDER BY nombre, id_tipo_respuesta
                """, new MapSqlParameterSource(),
                (rs, i) -> new Tipo_respuesta(rs.getLong("id_tipo_respuesta"),
                        rs.getString("nombre"), rs.getString("descripcion"), List.of()));
    }

    @Override
    public Optional<Tipo_respuesta> buscarTipoPorId(Long idTipoRespuesta) {
        var encontrados = jdbc.query("""
                SELECT id_tipo_respuesta, nombre, descripcion FROM tipo_respuesta
                WHERE id_tipo_respuesta = :idTipoRespuesta
                """, new MapSqlParameterSource("idTipoRespuesta", idTipoRespuesta),
                (rs, i) -> new Tipo_respuesta(rs.getLong("id_tipo_respuesta"),
                        rs.getString("nombre"), rs.getString("descripcion"), List.of()));
        if (encontrados.isEmpty()) return Optional.empty();
        Tipo_respuesta tipo = encontrados.getFirst();
        return Optional.of(new Tipo_respuesta(tipo.getId_tipo_respuesta(),
                tipo.getNombre(), tipo.getDescripcion(), items.buscarPorTipo(idTipoRespuesta)));
    }
    @Override
    public boolean existeNombreTipoRespuesta(String nombre) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM tipo_respuesta WHERE lower(btrim(nombre)) = lower(btrim(:nombre)))
                """, new MapSqlParameterSource("nombre", nombre), Boolean.class));
    }

    @Override
    public Long guardarTipoRespuesta(Tipo_respuesta tipo) {
        Long id = jdbc.queryForObject("""
                INSERT INTO tipo_respuesta(nombre, descripcion) VALUES (:nombre, :descripcion)
                RETURNING id_tipo_respuesta
                """, new MapSqlParameterSource("nombre", tipo.getNombre())
                .addValue("descripcion", tipo.getDescripcion()), Long.class);
        if (id == null) throw new IllegalStateException("No se pudo registrar la opción de respuesta.");
        return id;
    }
}
