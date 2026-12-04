package dao;

import domain.Candidato;
import jakarta.persistence.EntityManager;
import org.springframework.transaction.annotation.Transactional;
import domain.CantidadPorEstadoEvaluacion;
import domain.Cuestionario;
import domain.Enum_estado_cuestionario;
import domain.Enum_tipo_documento;
import domain.Evaluacion;
import domain.Usuario;
import java.util.LinkedHashMap;
import java.util.List;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@Transactional(readOnly = true)
public class EvaluacionDAOPostgres implements EvaluacionDAO {
    private final NamedParameterJdbcTemplate jdbc;

    private final EntityManager em;

    public EvaluacionDAOPostgres(NamedParameterJdbcTemplate jdbc, EntityManager em) {
        this.jdbc = jdbc;
        this.em = em;
    }

    @Override
    public List<Evaluacion> buscarPorPuesto(Integer codigoPuesto) {
        return em.createQuery("from EvaluacionRegistro e where e.puesto.id = :puesto order by e.id", EvaluacionRegistro.class)
                .setParameter("puesto", codigoPuesto).getResultList().stream().map(EvaluacionRegistro::resumen).toList();
    }

    @Override
    public List<Evaluacion> buscarEvaluacionesConCandidatos(Integer codigoPuesto, List<Long> idsEvaluacion) {
        if (idsEvaluacion.isEmpty()) return List.of();
        var parametros = new MapSqlParameterSource("puesto", codigoPuesto)
                .addValue("evaluaciones", idsEvaluacion);
        var evaluaciones = new LinkedHashMap<Long, Evaluacion>();
        jdbc.query("""
                SELECT ev.id_evaluacion, ev.nombre AS evaluacion,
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
            var evaluacion = evaluaciones.computeIfAbsent(id,
                    clave -> new Evaluacion(clave, valor(rs, "evaluacion")));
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

    private static String valor(java.sql.ResultSet rs, String columna) {
        try { return rs.getString(columna); }
        catch (java.sql.SQLException error) { throw new IllegalStateException(error); }
    }

    private static LocalDateTime fecha(Timestamp valor) {
        return valor == null ? null : valor.toLocalDateTime();
    }

    @Override
    public List<CantidadPorEstadoEvaluacion> contarCandidatosPorEstado(List<Integer> codigos) {
        if (codigos.isEmpty()) return List.of();
        return jdbc.query("""
                SELECT ev.codigo_puesto, ev.id_evaluacion, q.estado_cuestionario, COUNT(*) AS cantidad
                FROM evaluacion ev
                JOIN evaluacion_candidato ec ON ec.id_evaluacion = ev.id_evaluacion
                LEFT JOIN cuestionario q ON q.id_evaluacion = ec.id_evaluacion
                                         AND q.nro_candidato = ec.nro_candidato
                WHERE ev.codigo_puesto IN (:codigos)
                GROUP BY ev.codigo_puesto, ev.id_evaluacion, q.estado_cuestionario
                """, new MapSqlParameterSource("codigos", codigos), (rs, fila) -> {
            String estado = rs.getString("estado_cuestionario");
            return new CantidadPorEstadoEvaluacion(rs.getInt("codigo_puesto"), rs.getLong("id_evaluacion"),
                    estado == null ? null : Enum_estado_cuestionario.valueOf(estado), rs.getInt("cantidad"));
        });
    }

    @Override
    @Transactional
    public void guardar(Evaluacion evaluacion) {
        var registro = new EvaluacionRegistro(evaluacion.getNombre(),
                em.getReference(PuestoRegistro.class, evaluacion.getPuesto().getCodigo()));
        for (Candidato candidato : evaluacion.getCandidatos()) {
            registro.agregarCandidato(em.getReference(CandidatoRegistro.class, candidato.getNro_candidato()));
        }
        em.persist(registro);
        em.flush();
        evaluacion.setId_evaluacion(registro.getId());
    }
}
