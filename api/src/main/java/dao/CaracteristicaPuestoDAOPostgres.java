package dao;

import domain.Caracteristica_puesto;
import domain.Competencia;
import java.util.List;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CaracteristicaPuestoDAOPostgres implements CaracteristicaPuestoDAO {
    private final NamedParameterJdbcTemplate jdbc;

    public CaracteristicaPuestoDAOPostgres(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void guardar(Integer codigoPuesto, Caracteristica_puesto caracteristica) {
        jdbc.update("""
                INSERT INTO caracteristica_puesto(codigo_puesto, id_competencia, ponderacion_competencia)
                VALUES (:puesto, :competencia, :ponderacion)
                """, new MapSqlParameterSource("puesto", codigoPuesto)
                .addValue("competencia", caracteristica.getCompetencia().getId_competencia())
                .addValue("ponderacion", java.math.BigDecimal.valueOf(caracteristica.getPonderacion_competencia())));
    }

    @Override
    public List<Caracteristica_puesto> buscarCaracteristicas(Integer codigoPuesto) {
        return jdbc.query("""
                SELECT co.id_competencia, co.nombre, cp.ponderacion_competencia
                FROM caracteristica_puesto cp
                JOIN competencia co ON co.id_competencia = cp.id_competencia
                WHERE cp.codigo_puesto = :puesto
                ORDER BY co.nombre
                """, new MapSqlParameterSource("puesto", codigoPuesto), (rs, fila) -> {
            Competencia competencia = new Competencia(rs.getLong("id_competencia"), rs.getString("nombre")) {};
            return new Caracteristica_puesto(competencia, rs.getDouble("ponderacion_competencia"));
        });
    }
}
