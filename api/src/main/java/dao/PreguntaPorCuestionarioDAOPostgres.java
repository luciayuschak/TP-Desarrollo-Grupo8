package dao;

import domain.Bloque_cuestionario;
import domain.Competencia;
import domain.Factor;
import domain.Item_respuesta;
import domain.Ponderacion_respuesta;
import domain.Pregunta;
import domain.Pregunta_por_cuestionario;
import java.util.LinkedHashMap;
import java.math.BigDecimal;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PreguntaPorCuestionarioDAOPostgres implements PreguntaPorCuestionarioDAO {
    private final NamedParameterJdbcTemplate jdbc;

    public PreguntaPorCuestionarioDAOPostgres(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Pregunta_por_cuestionario> buscarPorBloques(List<Bloque_cuestionario> bloques) {
        if (bloques.isEmpty()) return List.of();
        Map<Long, Bloque_cuestionario> porId = new LinkedHashMap<>();
        for (var bloque : bloques) porId.put(bloque.getId_bloque(), bloque);
        var preguntas = jdbc.query("""
                SELECT pq.id_bloque, pq.id_pregunta_cuestionario, pq.id_pregunta, pq.orden_en_bloque,
                       pq.pregunta_texto, pq.nombre_pregunta,
                       pq.id_competencia_snapshot, co.nombre AS competencia,
                       pq.id_factor_snapshot, f.nombre AS factor,
                       pq.completa AS pregunta_completa, pq.id_respuesta_seleccionada,
                       pq.ponderacion_obtenida
                FROM pregunta_por_cuestionario pq
                JOIN bloque_cuestionario b ON b.id_bloque = pq.id_bloque
                JOIN factor f ON f.id_factor = pq.id_factor_snapshot
                JOIN competencia co ON co.id_competencia = pq.id_competencia_snapshot
                WHERE pq.id_bloque IN (:bloques)
                ORDER BY b.numero_de_bloque, pq.orden_en_bloque
                """, new MapSqlParameterSource("bloques", List.copyOf(porId.keySet())), (rs, fila) -> {
            Competencia competencia = new Competencia(rs.getLong("id_competencia_snapshot"),
                    rs.getString("competencia")) {};
            Factor factor = new Factor(rs.getLong("id_factor_snapshot"), rs.getString("factor"), competencia);
            Pregunta pregunta = new Pregunta(rs.getLong("id_pregunta"), rs.getString("nombre_pregunta"),
                    rs.getString("pregunta_texto"), factor);
            Long itemGuardado = (Long) rs.getObject("id_respuesta_seleccionada");
            Double ponderacion = rs.getObject("ponderacion_obtenida") == null ? null
                    : rs.getDouble("ponderacion_obtenida");
            return new Pregunta_por_cuestionario(rs.getLong("id_pregunta_cuestionario"),
                    porId.get(rs.getLong("id_bloque")), pregunta,
                    rs.getInt("orden_en_bloque"), rs.getBoolean("pregunta_completa"),
                    itemGuardado, ponderacion);
        });
        if (preguntas.isEmpty()) return List.of();
        Map<Long, Pregunta> preguntasPorId = new LinkedHashMap<>();
        for (var pregunta : preguntas)
            preguntasPorId.put(pregunta.getId_pregunta_cuestionario(), pregunta.getPregunta());
        jdbc.query("""
                SELECT opc.id_pregunta_cuestionario, opc.id_item_respuesta,
                       opc.descripcion, opc.ponderacion, i.orden
                FROM opcion_por_cuestionario opc
                JOIN item_respuesta i ON i.id_item_respuesta = opc.id_item_respuesta
                WHERE opc.id_pregunta_cuestionario IN (:ids)
                ORDER BY opc.id_pregunta_cuestionario, i.orden, opc.id_item_respuesta
                """, new MapSqlParameterSource("ids", List.copyOf(preguntasPorId.keySet())), rs -> {
            Pregunta pregunta = preguntasPorId.get(rs.getLong("id_pregunta_cuestionario"));
            if (pregunta != null) pregunta.agregarPonderacion(new Ponderacion_respuesta(
                    new Item_respuesta(rs.getLong("id_item_respuesta"), rs.getInt("orden"),
                            rs.getString("descripcion")), rs.getDouble("ponderacion")));
        });
        return preguntas;
    }

    @Override
    public void guardar(long idBloque, Pregunta_por_cuestionario pregunta) {
        Pregunta original = pregunta.getPregunta();
        var clave = new GeneratedKeyHolder();
        jdbc.update("""
                INSERT INTO pregunta_por_cuestionario(id_bloque, id_pregunta,
                    orden_en_bloque, completa, nombre_pregunta, pregunta_texto,
                    id_factor_snapshot, id_competencia_snapshot)
                VALUES (:bloque, :pregunta, :orden, FALSE, :nombre, :texto, :factor, :competencia)
                """, new MapSqlParameterSource("bloque", idBloque)
                .addValue("pregunta", original.getId_pregunta())
                .addValue("orden", pregunta.getOrden_en_bloque())
                .addValue("nombre", original.getNombrePregunta())
                .addValue("texto", original.getPregunta())
                .addValue("factor", original.getFactor().getId_factor())
                .addValue("competencia", original.getFactor().getCompetencia().getId_competencia()),
                clave, new String[]{"id_pregunta_cuestionario"});
        Number id = clave.getKey();
        if (id == null) throw new IllegalStateException("No se pudo guardar la pregunta del cuestionario.");
         
         
        for (var opcion : original.getPonderacionRespuestas()) {
            jdbc.update("""
                    INSERT INTO opcion_por_cuestionario
                        (id_pregunta_cuestionario, id_item_respuesta, descripcion, ponderacion)
                    VALUES (:pregunta, :item, :descripcion, :ponderacion)
                    """, new MapSqlParameterSource("pregunta", id.longValue())
                    .addValue("item", opcion.getItem_respuesta().getId_item_respuesta())
                    .addValue("descripcion", opcion.getItem_respuesta().getDescripcion())
                    .addValue("ponderacion", BigDecimal.valueOf(opcion.getPonderacion())));
        }
    }

    @Override
    public Map<Long, Map<Long, Double>> buscarMaximosPorCompetencia(List<Long> idsCuestionario) {
        if (idsCuestionario.isEmpty()) return Map.of();
        Map<Long, Map<Long, Double>> maximos = new LinkedHashMap<>();
        jdbc.query("""
                WITH por_pregunta AS (
                    SELECT b.id_cuestionario, pq.id_competencia_snapshot AS competencia,
                           pq.id_factor_snapshot AS factor, pq.id_pregunta_cuestionario,
                           MAX(o.ponderacion) AS maximo
                    FROM bloque_cuestionario b
                    JOIN pregunta_por_cuestionario pq ON pq.id_bloque = b.id_bloque
                    LEFT JOIN opcion_por_cuestionario o ON o.id_pregunta_cuestionario = pq.id_pregunta_cuestionario
                    WHERE b.id_cuestionario IN (:ids)
                    GROUP BY b.id_cuestionario, pq.id_competencia_snapshot,
                             pq.id_factor_snapshot, pq.id_pregunta_cuestionario
                ), por_factor AS (
                    SELECT id_cuestionario, competencia, factor,
                           CASE WHEN factor IS NOT NULL AND COUNT(*) = 2 AND COUNT(maximo) = 2
                                THEN SUM(maximo) / 2 END AS maximo
                    FROM por_pregunta GROUP BY id_cuestionario, competencia, factor
                )
                SELECT id_cuestionario, competencia, ROUND(AVG(maximo), 2) AS maximo
                FROM por_factor GROUP BY id_cuestionario, competencia
                HAVING competencia IS NOT NULL AND COUNT(*) = COUNT(maximo)
                """, new MapSqlParameterSource("ids", idsCuestionario), rs -> {
            maximos.computeIfAbsent(rs.getLong("id_cuestionario"), k -> new LinkedHashMap<>())
                    .put(rs.getLong("competencia"), rs.getDouble("maximo"));
        });
        return maximos;
    }

    @Override
    public void guardarRespuestas(Bloque_cuestionario bloque) {
        for (Pregunta_por_cuestionario pregunta : bloque.getPreguntas()) {
            int filas = jdbc.update("""
                    UPDATE pregunta_por_cuestionario
                    SET id_respuesta_seleccionada = :item,
                        ponderacion_obtenida = :ponderacion, completa = TRUE
                    WHERE id_pregunta_cuestionario = :pregunta AND id_bloque = :bloque
                      AND completa = FALSE
                    """, new MapSqlParameterSource("item", pregunta.getRespuesta_seleccionada().getId_item_respuesta())
                    .addValue("ponderacion", pregunta.getPonderacion_obtenida())
                    .addValue("pregunta", pregunta.getId_pregunta_cuestionario())
                    .addValue("bloque", bloque.getId_bloque()));
            if (filas != 1) throw new IllegalStateException("El bloque ya fue contestado o fue modificado.");
        }
    }

    @Override
    public void guardarBorrador(Bloque_cuestionario bloque) {
        for (Pregunta_por_cuestionario pregunta : bloque.getPreguntas()) {
            int filas = jdbc.update("""
                    UPDATE pregunta_por_cuestionario
                    SET id_respuesta_seleccionada = :item, ponderacion_obtenida = :ponderacion
                    WHERE id_pregunta_cuestionario = :pregunta AND id_bloque = :bloque
                      AND completa = FALSE
                    """, new MapSqlParameterSource("item", pregunta.getRespuesta_seleccionada() == null
                            ? null : pregunta.getRespuesta_seleccionada().getId_item_respuesta())
                    .addValue("ponderacion", pregunta.getPonderacion_obtenida())
                    .addValue("pregunta", pregunta.getId_pregunta_cuestionario())
                    .addValue("bloque", bloque.getId_bloque()));
            if (filas != 1) throw new IllegalStateException("No se pudo guardar el borrador del bloque.");
        }
    }
}
