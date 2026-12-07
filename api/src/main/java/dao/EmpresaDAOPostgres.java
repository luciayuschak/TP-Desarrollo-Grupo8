package dao;

import domain.Empresa;
import java.util.Optional;
import java.util.List;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class EmpresaDAOPostgres implements EmpresaDAO {
    private final NamedParameterJdbcTemplate jdbc;

    public EmpresaDAOPostgres(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Empresa> listar() {
        return jdbc.query("SELECT id_empresa, nombre, nro_contacto, email FROM empresa ORDER BY nombre, id_empresa",
                new MapSqlParameterSource(), (rs, fila) -> new Empresa(rs.getLong("id_empresa"), rs.getString("nombre"), rs.getString("nro_contacto"), rs.getString("email")));
    }

    @Override
    public Optional<Empresa> buscarPorId(Long id) {
        return jdbc.query("""
                SELECT id_empresa, nombre, nro_contacto, email FROM empresa WHERE id_empresa = :id
                """, new MapSqlParameterSource("id", id),
                (rs, fila) -> new Empresa(rs.getLong("id_empresa"), rs.getString("nombre"), rs.getString("nro_contacto"), rs.getString("email")))
                .stream().findFirst();
    }
}
