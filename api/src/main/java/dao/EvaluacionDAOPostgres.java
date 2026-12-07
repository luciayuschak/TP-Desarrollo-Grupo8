package dao;

import domain.Candidato;
import domain.Cuestionario;
import domain.Enum_estado_cuestionario;
import domain.Enum_tipo_documento;
import domain.Evaluacion;
import domain.Usuario;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class EvaluacionDAOPostgres implements EvaluacionDAO {
    private final NamedParameterJdbcTemplate jdbc;

    public EvaluacionDAOPostgres(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Evaluacion> buscarPorPuesto(Integer codigoPuesto) {
        return jdbc.query("""
                SELECT id_evaluacion, nombre, descripcion, fecha_inicio FROM evaluacion
                WHERE codigo_puesto = :puesto ORDER BY id_evaluacion
                """, new MapSqlParameterSource("puesto", codigoPuesto),
                (rs, fila) -> new Evaluacion(rs.getLong("id_evaluacion"), rs.getString("nombre"),
                        rs.getString("descripcion"), fecha(rs.getTimestamp("fecha_inicio"))));
    }

    @Override
    public List<Evaluacion> buscarEvaluacionesConCandidatos(Integer codigoPuesto, List<Long> idsEvaluacion) {
        if (idsEvaluacion.isEmpty()) return List.of();
        var parametros = new MapSqlParameterSource("puesto", codigoPuesto)
                .addValue("evaluaciones", idsEvaluacion);
        var evaluaciones = new LinkedHashMap<Long, Evaluacion>();
        jdbc.query("""
                SELECT ev.id_evaluacion, ev.nombre AS evaluacion, ev.descripcion AS evaluacion_descripcion,
                       ev.fecha_inicio AS evaluacion_inicio,
                       c.nro_candidato, u.nombre, u.apellido, u.tipo_documento, u.documento,
                       q.id_cuestionario, q.estado_cuestionario, q.fecha_inicio, q.fecha_fin,
                       q.fecha_ultimo_ingreso, q.cantidad_accesos
                FROM evaluacion ev
                JOIN evaluacion_candidato ec ON ec.id_evaluacion = ev.id_evaluacion
                JOIN candidato c ON c.nro_candidato = ec.nro_candidato
                JOIN usuario_sistema u ON u.id_usuario = c.id_usuario
                LEFT JOIN cuestionario q ON q.id_evaluacion = ec.id_evaluacion
                                       AND q.nro_candidato = ec.nro_candidato
                WHERE ev.codigo_puesto = :puesto AND ev.id_evaluacion IN (:evaluaciones)
                ORDER BY ev.id_evaluacion, u.apellido, u.nombre, c.nro_candidato
                """, parametros, rs -> {
            Long id = rs.getLong("id_evaluacion");
            var evaluacion = evaluaciones.get(id);
            if (evaluacion == null) {
                evaluacion = new Evaluacion(id, rs.getString("evaluacion"), rs.getString("evaluacion_descripcion"),
                        fecha(rs.getTimestamp("evaluacion_inicio")));
                evaluaciones.put(id, evaluacion);
            }
            var usuario = new Usuario(rs.getString("nombre"), rs.getString("apellido"),
                    rs.getString("documento"),
                    Enum_tipo_documento.valueOf(rs.getString("tipo_documento")));
            var candidato = new Candidato(rs.getInt("nro_candidato"), usuario);
            Long idCuestionario = (Long) rs.getObject("id_cuestionario");
            if (idCuestionario != null) {
                var cuestionario = new Cuestionario(idCuestionario,
                        Enum_estado_cuestionario.valueOf(rs.getString("estado_cuestionario")),
                        fecha(rs.getTimestamp("fecha_inicio")), fecha(rs.getTimestamp("fecha_fin")),
                        fecha(rs.getTimestamp("fecha_ultimo_ingreso")), rs.getInt("cantidad_accesos"));
                cuestionario.asociar(evaluacion, candidato);
                candidato.agregarCuestionario(cuestionario);
            }
            evaluacion.agregarCandidato(candidato);
        });
        return List.copyOf(evaluaciones.values());
    }

    private static LocalDateTime fecha(Timestamp valor) {
        return valor == null ? null : valor.toLocalDateTime();
    }

    @Override
    public Map<Integer, Integer> contarEvaluacionesCompletas(List<Integer> codigos) {
        if (codigos.isEmpty()) return Map.of();
         
         
        return aMapa(jdbc.query("""
                SELECT ev.codigo_puesto, COUNT(*) AS cantidad
                FROM evaluacion ev
                WHERE ev.codigo_puesto IN (:codigos)
                  AND EXISTS (SELECT 1 FROM evaluacion_candidato ec
                              WHERE ec.id_evaluacion = ev.id_evaluacion)
                  AND NOT EXISTS (
                      SELECT 1 FROM evaluacion_candidato ec
                      LEFT JOIN cuestionario q ON q.id_evaluacion = ec.id_evaluacion
                                              AND q.nro_candidato = ec.nro_candidato
                      WHERE ec.id_evaluacion = ev.id_evaluacion
                        AND (q.id_cuestionario IS NULL OR q.estado_cuestionario <> 'COMPLETO')
                  )
                GROUP BY ev.codigo_puesto
                """, new MapSqlParameterSource("codigos", codigos),
                (rs, fila) -> Map.entry(rs.getInt("codigo_puesto"), rs.getInt("cantidad"))));
    }

    private static Map<Integer, Integer> aMapa(List<Map.Entry<Integer, Integer>> filas) {
        var mapa = new HashMap<Integer, Integer>();
        for (var fila : filas) mapa.put(fila.getKey(), fila.getValue());
        return mapa;
    }

    @Override
    public void guardar(Evaluacion evaluacion) {
        var clave = new GeneratedKeyHolder();
        jdbc.update("""
                INSERT INTO evaluacion(codigo_puesto, nombre, descripcion, fecha_inicio)
                VALUES (:puesto, :nombre, :descripcion, :inicio)
                """, new MapSqlParameterSource("puesto", evaluacion.getPuesto().getCodigo())
                .addValue("nombre", evaluacion.getNombre()).addValue("descripcion", evaluacion.getDescripcion())
                .addValue("inicio", evaluacion.getFecha_inicio()), clave, new String[]{"id_evaluacion"});
        Number id = clave.getKey();
        if (id == null) throw new IllegalStateException("No se pudo obtener el ID de evaluación.");
        evaluacion.setId_evaluacion(id.longValue());

        for (Candidato candidato : evaluacion.getCandidatos()) {
            int numero = candidato.getNro_candidato();
            jdbc.update("""
                    INSERT INTO evaluacion_candidato(id_evaluacion, nro_candidato)
                    VALUES (:evaluacion, :candidato)
                    """, new MapSqlParameterSource("evaluacion", evaluacion.getId_evaluacion())
                    .addValue("candidato", numero));
        }
    }
}
