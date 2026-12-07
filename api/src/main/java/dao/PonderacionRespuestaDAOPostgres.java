package dao;

import domain.Ponderacion_respuesta;
import domain.Pregunta;

import java.math.BigDecimal;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PonderacionRespuestaDAOPostgres implements PonderacionRespuestaDAO {
    private final NamedParameterJdbcTemplate jdbc;

    public PonderacionRespuestaDAOPostgres(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void guardar(Pregunta pregunta) {
        for (Ponderacion_respuesta ponderacion : pregunta.getPonderacionRespuestas()) {
            jdbc.update("""
                    INSERT INTO pregunta_item_respuesta(id_pregunta, id_item_respuesta, ponderacion)
                    VALUES (:idPregunta, :idItemRespuesta, :ponderacion)
                    """, new MapSqlParameterSource()
                            .addValue("idPregunta", pregunta.getId_pregunta())
                            .addValue("idItemRespuesta", ponderacion.getItem_respuesta().getId_item_respuesta())
                            .addValue("ponderacion", BigDecimal.valueOf(ponderacion.getPonderacion())));
        }
    }

    @Override
    public void eliminarPorPregunta(Long idPregunta) {
        jdbc.update("DELETE FROM pregunta_item_respuesta WHERE id_pregunta = :id",
                new MapSqlParameterSource("id", idPregunta));
    }
}
