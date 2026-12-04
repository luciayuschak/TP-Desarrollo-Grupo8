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
                SELECT id_tipo_respuesta, nombre FROM tipo_respuesta
                ORDER BY nombre, id_tipo_respuesta
                """, new MapSqlParameterSource(),
                (rs, i) -> new Tipo_respuesta(rs.getLong("id_tipo_respuesta"),
                        rs.getString("nombre"), List.of()));
    }

    @Override
    public Optional<Tipo_respuesta> buscarTipoPorId(Long idTipoRespuesta) {
        var encontrados = jdbc.query("""
                SELECT id_tipo_respuesta, nombre FROM tipo_respuesta
                WHERE id_tipo_respuesta = :idTipoRespuesta
                """, new MapSqlParameterSource("idTipoRespuesta", idTipoRespuesta),
                (rs, i) -> new Tipo_respuesta(rs.getLong("id_tipo_respuesta"),
                        rs.getString("nombre"), List.of()));
        if (encontrados.isEmpty()) return Optional.empty();
        Tipo_respuesta tipo = encontrados.getFirst();
        return Optional.of(new Tipo_respuesta(tipo.getId_tipo_respuesta(),
                tipo.getNombre(), items.buscarPorTipo(idTipoRespuesta)));
    }
}
