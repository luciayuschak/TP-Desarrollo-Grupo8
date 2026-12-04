package dao;

import domain.Enum_tipo_documento;
import domain.Usuario;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class UsuarioDAOPostgres implements UsuarioDAO {
    private final NamedParameterJdbcTemplate jdbc;

    public UsuarioDAOPostgres(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Usuario> buscarPorDocumento(String tipoDocumento, String documento) {
        return jdbc.query("""
                SELECT nombre, apellido, documento, tipo_documento
                FROM usuario_sistema WHERE tipo_documento = :tipo AND documento = :documento
                """, new MapSqlParameterSource("tipo", tipoDocumento).addValue("documento", documento),
                (rs, fila) -> new Usuario(rs.getString("nombre"), rs.getString("apellido"),
                        rs.getString("documento"), Enum_tipo_documento.valueOf(rs.getString("tipo_documento"))))
                .stream().findFirst();
    }
}
