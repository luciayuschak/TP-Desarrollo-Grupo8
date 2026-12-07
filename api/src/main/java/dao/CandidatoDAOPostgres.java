package dao;

import domain.Candidato;
import domain.Enum_tipo_documento;
import domain.Usuario;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.time.LocalDate;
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
        String genero = rs.getString("genero");
        return new Candidato(rs.getInt("nro_candidato"), usuario,
                rs.getObject("fecha_de_nacimiento", LocalDate.class), genero == null ? null : genero.charAt(0),
                rs.getString("nacionalidad"), rs.getString("email"), rs.getString("escolaridad"),
                rs.getBoolean("eliminado"), rs.getString("contacto"));
    }

    @Override
    public List<Candidato> buscarCandidatos(String apellido, String nombre, Integer numero) {
        var sql = new StringBuilder("""
                SELECT c.nro_candidato, u.nombre, u.apellido, u.tipo_documento, u.documento,
                       c.fecha_de_nacimiento, c.genero, c.nacionalidad, c.email, c.escolaridad, c.eliminado, c.contacto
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
                SELECT c.nro_candidato, u.nombre, u.apellido, u.tipo_documento, u.documento,
                       c.fecha_de_nacimiento, c.genero, c.nacionalidad, c.email, c.escolaridad, c.eliminado, c.contacto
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
                SELECT c.nro_candidato, u.nombre, u.apellido, u.tipo_documento, u.documento,
                       c.fecha_de_nacimiento, c.genero, c.nacionalidad, c.email, c.escolaridad, c.eliminado, c.contacto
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
                SELECT DISTINCT c.nro_candidato, u.nombre, u.apellido, u.tipo_documento, u.documento,
                       c.fecha_de_nacimiento, c.genero, c.nacionalidad, c.email, c.escolaridad, c.eliminado, c.contacto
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

    @Override
    public void bloquearImportaciones() {
        jdbc.query("SELECT pg_advisory_xact_lock(6006)", new MapSqlParameterSource(), rs -> {});
    }

    @Override
    public Optional<Candidato> buscarParaImportacion(Integer numero) {
        return jdbc.query("""
                SELECT c.nro_candidato, u.nombre, u.apellido, u.tipo_documento, u.documento,
                       c.fecha_de_nacimiento, c.genero, c.nacionalidad, c.email, c.escolaridad, c.eliminado, c.contacto
                FROM candidato c JOIN usuario_sistema u ON u.id_usuario = c.id_usuario
                WHERE c.nro_candidato = :numero FOR UPDATE OF c, u
                """, new MapSqlParameterSource("numero", numero), (rs, fila) -> mapearCandidato(rs)).stream().findFirst();
    }

    private MapSqlParameterSource parametros(Candidato candidato) {
        var usuario = candidato.getUsuario();
        return new MapSqlParameterSource("numero", candidato.getNro_candidato())
                .addValue("nombre", usuario.getNombre()).addValue("apellido", usuario.getApellido())
                .addValue("tipo", usuario.getTipo_documento().name()).addValue("documento", usuario.getDocumento())
                .addValue("fecha", candidato.getFecha_de_nacimiento())
                .addValue("genero", candidato.getGenero() == null ? null : candidato.getGenero().toString())
                .addValue("nacionalidad", candidato.getNacionalidad()).addValue("email", candidato.getEmail())
                .addValue("escolaridad", candidato.getEscolaridad()).addValue("eliminado", candidato.isEliminado())
                .addValue("contacto", candidato.getContacto());
    }

    @Override
    public void crear(Candidato candidato) {
        jdbc.update("""
                WITH nuevo_usuario AS (
                    INSERT INTO usuario_sistema(nombre, apellido, tipo_documento, documento)
                    VALUES (:nombre, :apellido, :tipo, :documento) RETURNING id_usuario
                )
                INSERT INTO candidato(nro_candidato, id_usuario, fecha_de_nacimiento, genero,
                                      nacionalidad, email, escolaridad, eliminado, contacto)
                SELECT :numero, id_usuario, :fecha, :genero, :nacionalidad, :email, :escolaridad, :eliminado, :contacto
                FROM nuevo_usuario
                """, parametros(candidato));
    }

    @Override
    public void actualizar(Candidato candidato) {
        var p = parametros(candidato);
        int usuarios = jdbc.update("""
                UPDATE usuario_sistema SET nombre = :nombre, apellido = :apellido,
                    tipo_documento = :tipo, documento = :documento
                WHERE id_usuario = (SELECT id_usuario FROM candidato WHERE nro_candidato = :numero)
                """, p);
        int candidatos = jdbc.update("""
                UPDATE candidato SET fecha_de_nacimiento = :fecha, genero = :genero,
                    nacionalidad = :nacionalidad, email = :email, escolaridad = :escolaridad, eliminado = :eliminado
                WHERE nro_candidato = :numero
                """, p);
        if (usuarios != 1 || candidatos != 1) throw new IllegalStateException("No se pudo actualizar el candidato.");
    }

    @Override
    public void marcarEliminado(Integer numero) {
        int filas = jdbc.update("UPDATE candidato SET eliminado = TRUE WHERE nro_candidato = :numero",
                new MapSqlParameterSource("numero", numero));
        if (filas != 1) throw new IllegalStateException("No se pudo dar de baja el candidato.");
    }

    private static Map<Integer, Integer> aMapa(List<Map.Entry<Integer, Integer>> filas) {
        var mapa = new HashMap<Integer, Integer>();
        for (var fila : filas) mapa.put(fila.getKey(), fila.getValue());
        return mapa;
    }
}
