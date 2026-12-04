package dao;

import domain.Competencia;
import jakarta.persistence.EntityManager;
import org.springframework.transaction.annotation.Transactional;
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
@Transactional(readOnly = true)
public class ResultadoCompetenciaDAOPostgres implements ResultadoCompetenciaDAO {
    private final NamedParameterJdbcTemplate jdbc;

    private final EntityManager em;

    public ResultadoCompetenciaDAOPostgres(NamedParameterJdbcTemplate jdbc, EntityManager em) {
        this.jdbc = jdbc;
        this.em = em;
    }

    @Override
    @Transactional
    public void guardarResultados(List<Resultado_por_competencia> resultados) {
        for (var resultado : resultados) em.persist(new ResultadoCompetenciaRegistro(resultado));
        em.flush();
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
