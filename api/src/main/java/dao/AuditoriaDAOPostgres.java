package dao;

import domain.RegistroAuditoria;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AuditoriaDAOPostgres implements AuditoriaDAO {
    private final NamedParameterJdbcTemplate jdbc;

    public AuditoriaDAOPostgres(NamedParameterJdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public void registrar(RegistroAuditoria registro) {
        jdbc.update("""
                INSERT INTO auditoria(usuario, accion, entidad_afectada, id_entidad)
                VALUES (:usuario, :accion, :entidad, :id)
                """, new MapSqlParameterSource("usuario", registro.usuario())
                .addValue("accion", registro.accion()).addValue("entidad", registro.entidadAfectada())
                .addValue("id", registro.idEntidad()));
    }
}
