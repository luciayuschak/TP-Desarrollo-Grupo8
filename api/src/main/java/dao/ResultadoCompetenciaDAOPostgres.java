package dao;

import domain.Competencia;
import domain.Cuestionario;
import domain.Resultado_por_competencia;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ResultadoCompetenciaDAOPostgres implements ResultadoCompetenciaDAO {
    private final NamedParameterJdbcTemplate jdbc;

    public ResultadoCompetenciaDAOPostgres(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void guardarResultados(List<Resultado_por_competencia> resultados) {
        for (var resultado : resultados) {
            int filas = jdbc.update("""
                    INSERT INTO resultado_por_competencia(id_cuestionario, id_competencia, puntaje_obtenido)
                    VALUES (:cuestionario, :competencia, :puntaje)
                    """, new MapSqlParameterSource("cuestionario", resultado.getCuestionario().getId())
                    .addValue("competencia", resultado.getCompetencia().getId_competencia())
                    .addValue("puntaje", resultado.getPuntaje_obtenido()));
            if (filas != 1) throw new IllegalStateException("No se guardó el resultado de la competencia.");
        }
    }

    @Override
    public Map<Long, List<Resultado_por_competencia>> buscarResultados(Integer codigoPuesto,
                                                                         List<Long> idsCuestionario) {
        if (idsCuestionario.isEmpty()) return Map.of();
        var parametros = new MapSqlParameterSource("puesto", codigoPuesto)
                .addValue("cuestionarios", idsCuestionario);
        var filas = jdbc.query("""
                SELECT rc.id_cuestionario, rc.id_competencia, rc.puntaje_obtenido
                FROM resultado_por_competencia rc
                JOIN cuestionario q ON q.id_cuestionario = rc.id_cuestionario
                JOIN evaluacion ev ON ev.id_evaluacion = q.id_evaluacion
                WHERE rc.id_cuestionario IN (:cuestionarios)
                  AND ev.codigo_puesto = :puesto
                ORDER BY rc.id_cuestionario, rc.id_competencia
                """, parametros, (rs, fila) -> {
            var cuestionario = new Cuestionario(rs.getLong("id_cuestionario"));
            Competencia competencia = new Competencia(rs.getLong("id_competencia"), null) {};
            return new Resultado_por_competencia(cuestionario, competencia,
                    rs.getObject("puntaje_obtenido") == null ? null : rs.getDouble("puntaje_obtenido"));
        });
        Map<Long, List<Resultado_por_competencia>> agrupados = new LinkedHashMap<>();
        for (var resultado : filas) agrupados.computeIfAbsent(resultado.getCuestionario().getId(),
                id -> new ArrayList<>()).add(resultado);
        return agrupados;
    }
}
