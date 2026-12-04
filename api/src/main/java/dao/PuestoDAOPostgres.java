package dao;

import domain.Empresa;
import domain.Puesto;
import java.util.List;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PuestoDAOPostgres implements PuestoDAO {
    private final NamedParameterJdbcTemplate jdbc;

    public PuestoDAOPostgres(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Puesto> buscar(Integer codigo, String nombre, String empresa) {
        var sql = new StringBuilder("""
                SELECT p.codigo, p.nombre AS puesto, em.id_empresa, em.nombre AS empresa
                FROM puesto p JOIN empresa em ON em.id_empresa = p.id_empresa
                WHERE 1 = 1
                """);
        var parametros = new MapSqlParameterSource();
        if (codigo != null) {
            sql.append(" AND p.codigo = :codigo");
            parametros.addValue("codigo", codigo);
        }
        if (nombre != null) {
            sql.append(" AND lower(p.nombre) = lower(:nombre)");
            parametros.addValue("nombre", nombre);
        }
        if (empresa != null) {
            sql.append(" AND lower(em.nombre) = lower(:empresa)");
            parametros.addValue("empresa", empresa);
        }
        sql.append(" ORDER BY p.nombre, p.codigo");
        return jdbc.query(sql.toString(), parametros, (rs, fila) -> new Puesto(
                rs.getInt("codigo"), rs.getString("puesto"),
                new Empresa(rs.getLong("id_empresa"), rs.getString("empresa"))));
    }

    @Override
    public List<Puesto> listarOpciones() {
        return buscar(null, null, null);
    }
}
