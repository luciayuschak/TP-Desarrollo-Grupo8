package dao;

import domain.Competencia;
import domain.Factor;
import domain.Pregunta;
import domain.Item_respuesta;
import domain.Ponderacion_respuesta;
import java.util.LinkedHashMap;
import java.util.List;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class PreguntaDAOPostgres implements PreguntaDAO {
    private final NamedParameterJdbcTemplate jdbc;

    public PreguntaDAOPostgres(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Pregunta> buscar(String competencia, String factor, String nombrePregunta) {
        StringBuilder sql = new StringBuilder("""
                SELECT p.id_pregunta, p.nombre_pregunta, p.pregunta,
                       f.id_factor, f.nombre AS factor,
                       c.id_competencia, c.nombre AS competencia
                FROM pregunta p
                JOIN factor f ON f.id_factor = p.id_factor
                JOIN competencia c ON c.id_competencia = f.id_competencia
                WHERE p.eliminada = FALSE AND f.eliminado = FALSE AND c.eliminada = FALSE
                """);
        var parametros = new MapSqlParameterSource();
         
        if (competencia != null) {
            sql.append(" AND strpos(lower(c.nombre), lower(:competencia)) > 0");
            parametros.addValue("competencia", competencia);
        }
        if (factor != null) {
            sql.append(" AND strpos(lower(f.nombre), lower(:factor)) > 0");
            parametros.addValue("factor", factor);
        }
        if (nombrePregunta != null) {
            sql.append(" AND strpos(lower(p.nombre_pregunta), lower(:nombrePregunta)) > 0");
            parametros.addValue("nombrePregunta", nombrePregunta);
        }
        sql.append(" ORDER BY c.nombre, f.nombre, p.nombre_pregunta, p.id_pregunta");
        return jdbc.query(sql.toString(), parametros, (rs, fila) -> {
             
             
            Competencia competenciaDominio = new Competencia(
                    rs.getLong("id_competencia"), rs.getString("competencia")) {};
            var factorDominio = new Factor(rs.getLong("id_factor"),
                    rs.getString("factor"), competenciaDominio);
            return new Pregunta(rs.getLong("id_pregunta"), rs.getString("nombre_pregunta"), rs.getString("pregunta"), factorDominio);
        });
    }

    @Override
    public boolean existeNombreEnFactor(Long idFactor, String nombrePregunta) {
        Integer cantidad = jdbc.queryForObject("""
                SELECT COUNT(*) FROM pregunta WHERE id_factor = :idFactor AND eliminada = FALSE
                AND LOWER(BTRIM(nombre_pregunta)) = LOWER(BTRIM(:nombre))
                """, new MapSqlParameterSource().addValue("idFactor", idFactor)
                        .addValue("nombre", nombrePregunta), Integer.class);
        return cantidad != null && cantidad > 0;
    }

    @Override
    public boolean existeTextoEnFactor(Long idFactor, String textoPregunta) {
        Integer cantidad = jdbc.queryForObject("""
                SELECT COUNT(*) FROM pregunta WHERE id_factor = :idFactor AND eliminada = FALSE
                AND LOWER(BTRIM(pregunta)) = LOWER(BTRIM(:texto))
                """, new MapSqlParameterSource().addValue("idFactor", idFactor)
                        .addValue("texto", textoPregunta), Integer.class);
        return cantidad != null && cantidad > 0;
    }

    @Override
    public List<Pregunta> buscarPreguntasEvaluables(Integer codigoPuesto) {
         
         
        var preguntas = new LinkedHashMap<Long, Pregunta>();
        jdbc.query("""
                SELECT p.id_pregunta, p.nombre_pregunta, p.pregunta, f.id_factor, f.nombre AS factor,
                       co.id_competencia, co.nombre AS competencia,
                       i.id_item_respuesta, i.orden, i.descripcion AS opcion, ROUND(pr.ponderacion, 4) AS ponderacion
                FROM caracteristica_puesto cp
                JOIN competencia co ON co.id_competencia = cp.id_competencia AND NOT co.eliminada
                JOIN factor f ON f.id_competencia = co.id_competencia AND NOT f.eliminado
                JOIN pregunta p ON p.id_factor = f.id_factor AND NOT p.eliminada
                JOIN pregunta_item_respuesta pr ON pr.id_pregunta = p.id_pregunta
                JOIN item_respuesta i ON i.id_item_respuesta = pr.id_item_respuesta
                WHERE cp.codigo_puesto = :puesto
                  AND EXISTS (SELECT 1 FROM item_respuesta i WHERE i.id_tipo_respuesta = p.id_tipo_respuesta)
                  AND (SELECT count(*) FROM pregunta_item_respuesta pr
                       WHERE pr.id_pregunta = p.id_pregunta)
                      = (SELECT count(*) FROM item_respuesta i
                         WHERE i.id_tipo_respuesta = p.id_tipo_respuesta)
                  AND (SELECT COALESCE(sum(pr.ponderacion), 0)
                       FROM pregunta_item_respuesta pr WHERE pr.id_pregunta = p.id_pregunta) = 10
                  AND NOT EXISTS (
                      SELECT 1 FROM pregunta_item_respuesta pr
                      JOIN item_respuesta i ON i.id_item_respuesta = pr.id_item_respuesta
                      WHERE pr.id_pregunta = p.id_pregunta AND i.id_tipo_respuesta <> p.id_tipo_respuesta
                  )
                ORDER BY co.nombre, f.nombre, p.id_pregunta, i.orden, i.id_item_respuesta
                """, new MapSqlParameterSource("puesto", codigoPuesto), rs -> {
            Competencia comp = new Competencia(rs.getLong("id_competencia"), rs.getString("competencia")) {};
            Factor factor = new Factor(rs.getLong("id_factor"), rs.getString("factor"), comp);
            long id = rs.getLong("id_pregunta");
            Pregunta pregunta = preguntas.get(id);
            if (pregunta == null) {
                pregunta = new Pregunta(id, rs.getString("nombre_pregunta"), rs.getString("pregunta"), factor);
                preguntas.put(id, pregunta);
            }
            pregunta.agregarPonderacion(new Ponderacion_respuesta(
                    new Item_respuesta(rs.getLong("id_item_respuesta"), rs.getInt("orden"),
                            rs.getString("opcion")), rs.getDouble("ponderacion")));
        });
        return List.copyOf(preguntas.values());
    }

    @Override
    public Pregunta guardar(Pregunta pregunta) {
        var parametros = new MapSqlParameterSource()
                .addValue("idFactor", pregunta.getFactor().getId_factor())
                .addValue("idTipo", pregunta.getTipo_respuesta().getId_tipo_respuesta())
                .addValue("nombre", pregunta.getNombrePregunta())
                .addValue("pregunta", pregunta.getPregunta())
                .addValue("descripcion", pregunta.getDescripcion());
        KeyHolder claves = new GeneratedKeyHolder();
        jdbc.update("""
                INSERT INTO pregunta(id_factor, id_tipo_respuesta, nombre_pregunta,
                                     pregunta, descripcion, eliminada)
                VALUES (:idFactor, :idTipo, :nombre, :pregunta, :descripcion, FALSE)
                """, parametros, claves, new String[]{"id_pregunta"});
        Number id = claves.getKey();
        if (id == null) throw new IllegalStateException("No se pudo obtener el ID de la pregunta.");
        pregunta.setId_pregunta(id.longValue());
        return pregunta;
    }

    @Override
    public java.util.Optional<Pregunta> buscarPreguntaActivaPorId(Long id) {
        var preguntas = new LinkedHashMap<Long, Pregunta>();
        jdbc.query("""
                SELECT p.id_pregunta, p.nombre_pregunta, p.pregunta, p.descripcion,
                       f.id_factor, f.nombre AS factor, c.id_competencia, c.nombre AS competencia,
                       t.id_tipo_respuesta, t.nombre AS tipo,
                       i.id_item_respuesta, i.orden, i.descripcion AS opcion, pr.ponderacion
                FROM pregunta p JOIN factor f ON f.id_factor = p.id_factor
                JOIN competencia c ON c.id_competencia = f.id_competencia
                JOIN tipo_respuesta t ON t.id_tipo_respuesta = p.id_tipo_respuesta
                LEFT JOIN item_respuesta i ON i.id_tipo_respuesta = t.id_tipo_respuesta
                LEFT JOIN pregunta_item_respuesta pr ON pr.id_pregunta = p.id_pregunta
                    AND pr.id_item_respuesta = i.id_item_respuesta
                WHERE p.id_pregunta = :id AND NOT p.eliminada AND NOT f.eliminado AND NOT c.eliminada
                ORDER BY i.orden, i.id_item_respuesta
                """, new MapSqlParameterSource("id", id), rs -> {
            Pregunta pregunta = preguntas.get(id);
            if (pregunta == null) {
                var competencia = new Competencia(rs.getLong("id_competencia"), rs.getString("competencia"));
                var factor = new Factor(rs.getLong("id_factor"), rs.getString("factor"), competencia);
                var tipo = new domain.Tipo_respuesta(rs.getLong("id_tipo_respuesta"), rs.getString("tipo"), List.of());
                pregunta = new Pregunta(rs.getString("nombre_pregunta"), rs.getString("pregunta"),
                        rs.getString("descripcion"), factor, tipo, List.of());
                pregunta.setId_pregunta(id);
                preguntas.put(id, pregunta);
            }
            if (rs.getObject("id_item_respuesta") != null) {
                var item = new Item_respuesta(rs.getLong("id_item_respuesta"), rs.getInt("orden"), rs.getString("opcion"));
                var peso = rs.getBigDecimal("ponderacion");
                pregunta.agregarPonderacion(new Ponderacion_respuesta(item, peso == null ? null : peso.doubleValue()));
            }
        });
        return java.util.Optional.ofNullable(preguntas.get(id));
    }

    @Override
    public boolean existeNombreEnFactorExcepto(Long idFactor, String nombre, Long idPregunta) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM pregunta WHERE id_factor = :factor AND NOT eliminada
                AND id_pregunta <> :id AND lower(btrim(nombre_pregunta)) = lower(btrim(:valor)))
                """, new MapSqlParameterSource("factor", idFactor).addValue("id", idPregunta).addValue("valor", nombre), Boolean.class));
    }

    @Override
    public boolean existeTextoEnFactorExcepto(Long idFactor, String texto, Long idPregunta) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM pregunta WHERE id_factor = :factor AND NOT eliminada
                AND id_pregunta <> :id AND lower(btrim(pregunta)) = lower(btrim(:valor)))
                """, new MapSqlParameterSource("factor", idFactor).addValue("id", idPregunta).addValue("valor", texto), Boolean.class));
    }

    @Override
    public void actualizar(Pregunta pregunta) {
        int filas = jdbc.update("""
                UPDATE pregunta SET nombre_pregunta = :nombre, pregunta = :texto,
                    descripcion = :descripcion, id_tipo_respuesta = :tipo
                WHERE id_pregunta = :id AND id_factor = :factor AND NOT eliminada
                """, new MapSqlParameterSource("id", pregunta.getId_pregunta())
                .addValue("factor", pregunta.getFactor().getId_factor())
                .addValue("nombre", pregunta.getNombrePregunta()).addValue("texto", pregunta.getPregunta())
                .addValue("descripcion", pregunta.getDescripcion())
                .addValue("tipo", pregunta.getTipo_respuesta().getId_tipo_respuesta()));
        if (filas != 1) throw new IllegalArgumentException("La pregunta ya no está disponible.");
    }

    @Override
    public void eliminarLogicamente(Long idPregunta) {
        int filas = jdbc.update("UPDATE pregunta SET eliminada = TRUE WHERE id_pregunta = :id AND NOT eliminada",
                new MapSqlParameterSource("id", idPregunta));
        if (filas != 1) throw new IllegalArgumentException("La pregunta ya no está disponible.");
    }
}
