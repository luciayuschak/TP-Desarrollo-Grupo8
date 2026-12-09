package dao;

import domain.Candidato;
import domain.Cuestionario;
import domain.Empresa;
import domain.Enum_estado_cuestionario;
import domain.Enum_tipo_documento;
import domain.Evaluacion;
import domain.Puesto;
import domain.Usuario;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.beans.factory.annotation.Value;

@Repository
public class CuestionarioDAOPostgres implements CuestionarioDAO {
    private final NamedParameterJdbcTemplate jdbc;
    private final int maximoActivo;
    private final int maximoProceso;
    private final int maximoAccesos;
    public CuestionarioDAOPostgres(NamedParameterJdbcTemplate jdbc,
            @Value("${cuestionario.tiempo-activo-segundos:604800}") int maximoActivo,
            @Value("${cuestionario.tiempo-en-proceso-segundos:7200}") int maximoProceso,
            @Value("${cuestionario.accesos-maximos:5}") int maximoAccesos) {
        if (maximoActivo < 1 || maximoProceso < 1 || maximoAccesos < 1)
            throw new IllegalArgumentException("Los límites del cuestionario deben ser positivos.");
        this.jdbc = jdbc;
        this.maximoActivo = maximoActivo;
        this.maximoProceso = maximoProceso;
        this.maximoAccesos = maximoAccesos;
    }

    private static final String DATOS = """
            SELECT q.id_cuestionario, q.estado_cuestionario, q.fecha_activacion,
                   q.fecha_inicio, q.fecha_fin, q.fecha_ultimo_ingreso,
                   q.cantidad_accesos, q.cantidad_accesos_max,
                   q.tiempo_max_activo_segundos, q.tiempo_max_segundos,
                   q.hash_clave_ingreso, c.nro_candidato,
                   u.nombre, u.apellido, u.documento, u.tipo_documento,
                   ev.id_evaluacion, ev.nombre AS evaluacion_nombre, ev.descripcion AS evaluacion_descripcion,
                   ev.fecha_inicio AS evaluacion_inicio,
                   p.codigo AS codigo_puesto, p.nombre AS puesto_nombre,
                   em.id_empresa, em.nombre AS empresa_nombre
            FROM cuestionario q
            JOIN candidato c ON c.nro_candidato = q.nro_candidato AND NOT c.eliminado
            JOIN usuario_sistema u ON u.id_usuario = c.id_usuario
            JOIN evaluacion ev ON ev.id_evaluacion = q.id_evaluacion
            JOIN puesto p ON p.codigo = ev.codigo_puesto
            JOIN empresa em ON em.id_empresa = p.id_empresa
            """;

    private static LocalDateTime fecha(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }

    private static Cuestionario cuestionario(ResultSet rs) throws SQLException {
        Usuario usuario = new Usuario(rs.getString("nombre"), rs.getString("apellido"),
                rs.getString("documento"), Enum_tipo_documento.valueOf(rs.getString("tipo_documento")));
        Candidato candidato = new Candidato(rs.getInt("nro_candidato"), usuario);
        Puesto puesto = new Puesto(rs.getInt("codigo_puesto"), rs.getString("puesto_nombre"),
                new Empresa(rs.getLong("id_empresa"), rs.getString("empresa_nombre")));
        Evaluacion evaluacion = new Evaluacion(rs.getString("evaluacion_nombre"), rs.getString("evaluacion_descripcion"),
                fecha(rs.getTimestamp("evaluacion_inicio")), puesto);
        evaluacion.setId_evaluacion(rs.getLong("id_evaluacion"));
        return new Cuestionario(rs.getLong("id_cuestionario"),
                Enum_estado_cuestionario.valueOf(rs.getString("estado_cuestionario")),
                fecha(rs.getTimestamp("fecha_activacion")), fecha(rs.getTimestamp("fecha_inicio")),
                fecha(rs.getTimestamp("fecha_fin")), fecha(rs.getTimestamp("fecha_ultimo_ingreso")),
                rs.getInt("cantidad_accesos"), rs.getInt("cantidad_accesos_max"),
                rs.getInt("tiempo_max_activo_segundos"), rs.getInt("tiempo_max_segundos"),
                rs.getString("hash_clave_ingreso"), evaluacion, candidato);
    }

    @Override
    public Cuestionario buscarPorDocumento(String tipoDocumento, String documento) {
        var consulta = DATOS + """
                WHERE u.tipo_documento = :tipo AND u.documento = :documento
                  AND q.estado_cuestionario IN ('ACTIVO', 'EN_PROCESO')
                FOR UPDATE OF q
                """;
        var encontrados = jdbc.query(consulta,
                new MapSqlParameterSource("tipo", tipoDocumento).addValue("documento", documento),
                (rs, fila) -> cuestionario(rs));
        return encontrados.isEmpty() ? null : encontrados.getFirst();
    }

    @Override
    public Cuestionario buscarPorId(long idCuestionario) {
        var encontrados = jdbc.query(DATOS + "WHERE q.id_cuestionario = :id FOR UPDATE OF q",
                new MapSqlParameterSource("id", idCuestionario),
                (rs, fila) -> cuestionario(rs));
        return encontrados.isEmpty() ? null : encontrados.getFirst();
    }

    @Override
    public List<Cuestionario> buscarPendientesPorCandidatos(List<Integer> numeros) {
        if (numeros.isEmpty()) return List.of();
        return jdbc.query(DATOS + """
                WHERE q.nro_candidato IN (:numeros)
                  AND q.estado_cuestionario IN ('ACTIVO', 'EN_PROCESO')
                ORDER BY q.nro_candidato, q.id_cuestionario
                FOR UPDATE OF q
                """, new MapSqlParameterSource("numeros", numeros),
                (rs, fila) -> cuestionario(rs));
    }

    @Override
    public void actualizar(Cuestionario cuestionario) {
        int filas = jdbc.update("""
                UPDATE cuestionario
                SET estado_cuestionario = :estado, fecha_inicio = :inicio,
                    fecha_fin = :fin, fecha_ultimo_ingreso = :ultimo,
                    cantidad_accesos = :accesos
                WHERE id_cuestionario = :id
                """, new MapSqlParameterSource("estado", cuestionario.getEstado_cuestionario().name())
                .addValue("inicio", cuestionario.getFecha_inicio())
                .addValue("fin", cuestionario.getFecha_fin())
                .addValue("ultimo", cuestionario.getFecha_ultimo_ingreso())
                .addValue("accesos", cuestionario.getCantidad_accesos())
                .addValue("id", cuestionario.getId()));
        if (filas != 1) throw new IllegalStateException("No se pudo actualizar el cuestionario.");
    }

    @Override
    public long guardar(Cuestionario cuestionario) {
        var claveCuestionario = new GeneratedKeyHolder();
        jdbc.update("""
                INSERT INTO cuestionario(id_evaluacion, nro_candidato, estado_cuestionario,
                                         fecha_activacion, hash_clave_ingreso, cantidad_accesos,
                                         tiempo_max_activo_segundos, tiempo_max_segundos, cantidad_accesos_max)
                VALUES (:evaluacion, :candidato, 'ACTIVO', :fecha, :hash, 0,
                        :activo, :proceso, :accesos)
                """, new MapSqlParameterSource("evaluacion", cuestionario.getEvaluacion().getId_evaluacion())
                .addValue("candidato", cuestionario.getCandidato().getNro_candidato())
                .addValue("fecha", cuestionario.getFecha_activacion())
                .addValue("hash", cuestionario.getHash_clave_ingreso())
                .addValue("activo", maximoActivo).addValue("proceso", maximoProceso)
                .addValue("accesos", maximoAccesos),
                claveCuestionario, new String[]{"id_cuestionario"});
        Number id = claveCuestionario.getKey();
        if (id == null) throw new IllegalStateException("No se pudo obtener el ID de cuestionario.");
        return id.longValue();
    }
}
