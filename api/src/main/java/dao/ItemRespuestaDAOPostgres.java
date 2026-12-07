package dao;

import domain.Item_respuesta;
import java.util.List;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ItemRespuestaDAOPostgres implements ItemRespuestaDAO {
    private final NamedParameterJdbcTemplate jdbc;

    public ItemRespuestaDAOPostgres(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Item_respuesta> buscarPorTipo(Long idTipoRespuesta) {
        return jdbc.query("""
                SELECT id_item_respuesta, orden, descripcion FROM item_respuesta
                WHERE id_tipo_respuesta = :idTipoRespuesta
                ORDER BY orden, id_item_respuesta
                """, new MapSqlParameterSource("idTipoRespuesta", idTipoRespuesta),
                (rs, i) -> new Item_respuesta(rs.getLong("id_item_respuesta"),
                        rs.getInt("orden"), rs.getString("descripcion")));
    }
    @Override
    public void guardarItemRespuesta(Long idTipoRespuesta, Item_respuesta item) {
        jdbc.update("""
                INSERT INTO item_respuesta(id_tipo_respuesta, orden, descripcion)
                VALUES (:tipo, :orden, :descripcion)
                """, new MapSqlParameterSource("tipo", idTipoRespuesta)
                .addValue("orden", item.getOrden_visualizacion())
                .addValue("descripcion", item.getDescripcion()));
    }
}
