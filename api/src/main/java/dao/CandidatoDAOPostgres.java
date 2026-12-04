package dao;

import domain.Candidato;
import domain.Enum_tipo_documento;
import domain.Usuario;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CandidatoDAOPostgres implements CandidatoDAO {
    private final NamedParameterJdbcTemplate jdbc;

    public CandidatoDAOPostgres(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static Candidato mapearCandidato(java.sql.ResultSet rs) throws java.sql.SQLException {
        var usuario = new Usuario(rs.getString("nombre"), rs.getString("apellido"),
                rs.getString("documento"), Enum_tipo_documento.valueOf(rs.getString("tipo_documento")));
        return new Candidato(rs.getInt("nro_candidato"), usuario);
    }

    @Override
    public List<Candidato> buscarCandidatos(String apellido, String nombre, Integer numero) {
        var sql = new StringBuilder("""
                SELECT c.nro_candidato, u.nombre, u.apellido, u.tipo_documento, u.documento
                FROM candidato c JOIN usuario_sistema u ON u.id_usuario = c.id_usuario
                WHERE NOT c.eliminado
                """);
        var parametros = new MapSqlParameterSource();
        if (apellido != null && !apellido.isBlank()) {
            sql.append(" AND UPPER(u.apellido) LIKE :apellido");
            parametros.addValue("apellido", "%" + escaparLike(apellido.strip().toUpperCase(java.util.Locale.ROOT)) + "%");
        }
        if (nombre != null && !nombre.isBlank()) {
            sql.append(" AND UPPER(u.nombre) LIKE :nombre");
            parametros.addValue("nombre", "%" + escaparLike(nombre.strip().toUpperCase(java.util.Locale.ROOT)) + "%");
        }
        if (numero != null) {
            sql.append(" AND c.nro_candidato = :numero");
            parametros.addValue("numero", numero);
        }
        sql.append(" ORDER BY u.apellido, u.nombre, c.nro_candidato");
         
        String consulta = sql.toString();
         
        if (apellido != null && !apellido.isBlank()) consulta = consulta.replace("LIKE :apellido", "LIKE :apellido ESCAPE '!'");
        if (nombre != null && !nombre.isBlank()) consulta = consulta.replace("LIKE :nombre", "LIKE :nombre ESCAPE '!'");
        return jdbc.query(consulta, parametros, (rs, fila) -> mapearCandidato(rs));
    }

    private static String escaparLike(String texto) {
        return texto.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    @Override
    public List<Candidato> buscarPorNumeros(List<Integer> numeros) {
        if (numeros.isEmpty()) return List.of();
        return jdbc.query("""
                SELECT c.nro_candidato, u.nombre, u.apellido, u.tipo_documento, u.documento
                FROM candidato c JOIN usuario_sistema u ON u.id_usuario = c.id_usuario
                WHERE c.nro_candidato IN (:numeros) AND NOT c.eliminado
                ORDER BY u.apellido, u.nombre, c.nro_candidato
                """, new MapSqlParameterSource("numeros", numeros),
                (rs, fila) -> mapearCandidato(rs));
    }

    @Override
    public List<Candidato> bloquearYBuscarCandidatos(List<Integer> numeros) {
        if (numeros.isEmpty()) return List.of();
        return jdbc.query("""
                SELECT c.nro_candidato, u.nombre, u.apellido, u.tipo_documento, u.documento
                FROM candidato c JOIN usuario_sistema u ON u.id_usuario = c.id_usuario
                WHERE c.nro_candidato IN (:numeros) AND NOT c.eliminado
                ORDER BY c.nro_candidato FOR UPDATE OF c
                """, new MapSqlParameterSource("numeros", numeros),
                (rs, fila) -> mapearCandidato(rs));
    }

    @Override
    public List<Candidato> buscarConCuestionarioPendiente(List<Integer> numeros) {
        if (numeros.isEmpty()) return List.of();
        return jdbc.query("""
                SELECT DISTINCT c.nro_candidato, u.nombre, u.apellido, u.tipo_documento, u.documento
                FROM candidato c JOIN usuario_sistema u ON u.id_usuario = c.id_usuario
                JOIN cuestionario q ON q.nro_candidato = c.nro_candidato
                WHERE c.nro_candidato IN (:numeros)
                  AND q.estado_cuestionario IN ('ACTIVO', 'EN_PROCESO')
                ORDER BY u.apellido, u.nombre, c.nro_candidato
                """, new MapSqlParameterSource("numeros", numeros),
                (rs, fila) -> mapearCandidato(rs));
    }

    @Override
    public Map<Integer, Integer> contarCandidatos(List<Integer> codigos) {
        if (codigos.isEmpty()) return Map.of();
        return aMapa(jdbc.query("""
                SELECT ev.codigo_puesto, COUNT(DISTINCT ec.nro_candidato) AS cantidad
                FROM evaluacion ev JOIN evaluacion_candidato ec ON ec.id_evaluacion = ev.id_evaluacion
                WHERE ev.codigo_puesto IN (:codigos)
                GROUP BY ev.codigo_puesto
                """, new MapSqlParameterSource("codigos", codigos),
                (rs, fila) -> Map.entry(rs.getInt("codigo_puesto"), rs.getInt("cantidad"))));
    }

    private static Map<Integer, Integer> aMapa(List<Map.Entry<Integer, Integer>> filas) {
        var mapa = new HashMap<Integer, Integer>();
        for (var fila : filas) mapa.put(fila.getKey(), fila.getValue());
        return mapa;
    }
}
