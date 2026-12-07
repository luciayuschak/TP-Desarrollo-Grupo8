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
                SELECT p.codigo, p.nombre AS puesto, p.descripcion, p.eliminada, em.id_empresa, em.nombre AS empresa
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
                rs.getInt("codigo"), rs.getString("puesto"), rs.getString("descripcion"),
                new Empresa(rs.getLong("id_empresa"), rs.getString("empresa")), rs.getBoolean("eliminada")));
    }

    @Override
    public boolean existeCodigo(Integer codigo) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM puesto WHERE codigo = :codigo)",
                new MapSqlParameterSource("codigo", codigo), Boolean.class));
    }

    @Override
    public boolean existeNombre(String nombre) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM puesto WHERE lower(btrim(nombre)) = lower(btrim(:nombre)))",
                new MapSqlParameterSource("nombre", nombre), Boolean.class));
    }

    @Override
    public void guardar(Puesto puesto) {
        jdbc.update("INSERT INTO puesto(codigo, nombre, descripcion, id_empresa) VALUES (:codigo, :nombre, :descripcion, :empresa)",
                new MapSqlParameterSource("codigo", puesto.getCodigo()).addValue("nombre", puesto.getNombre())
                        .addValue("descripcion", puesto.getDescripcion()).addValue("empresa", puesto.getEmpresa().getId_empresa()));
    }

    @Override
    public List<Puesto> listarOpciones() {
        return buscar(null, null, null);
    }
}
