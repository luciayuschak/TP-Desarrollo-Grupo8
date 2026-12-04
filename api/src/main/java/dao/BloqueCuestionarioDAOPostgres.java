package dao;

import domain.Bloque_cuestionario;
import java.util.List;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class BloqueCuestionarioDAOPostgres implements BloqueCuestionarioDAO {
    private final NamedParameterJdbcTemplate jdbc;

    private final PreguntaPorCuestionarioDAO preguntas;

    public BloqueCuestionarioDAOPostgres(NamedParameterJdbcTemplate jdbc,
                                       PreguntaPorCuestionarioDAO preguntas) {
        this.jdbc = jdbc;
        this.preguntas = preguntas;
    }

    @Override
    public List<Bloque_cuestionario> buscarBloques(long idCuestionario) {
        var bloques = jdbc.query("""
                SELECT id_bloque, numero_de_bloque, cantidad_de_preguntas, completo
                FROM bloque_cuestionario
                WHERE id_cuestionario = :cuestionario
                ORDER BY numero_de_bloque
                """, new MapSqlParameterSource("cuestionario", idCuestionario),
                (rs, fila) -> new Bloque_cuestionario(rs.getLong("id_bloque"),
                        rs.getInt("numero_de_bloque"), rs.getInt("cantidad_de_preguntas"),
                        rs.getBoolean("completo")));
        for (var pregunta : preguntas.buscarPorBloques(bloques)) {
            pregunta.getBloque_cuestionario().agregarPreguntaPersistida(pregunta);
        }
        int numeroEsperado = 1;
        for (var bloque : bloques) {
            if (bloque.getNumero_de_bloque() != numeroEsperado++ ||
                    bloque.getPreguntas().size() != bloque.getCantidad_de_preguntas())
                throw new IllegalStateException("La estructura guardada del cuestionario está incompleta.");
        }
        return List.copyOf(bloques);
    }

    @Override
    public long guardar(long idCuestionario, Bloque_cuestionario bloque) {
        var claveBloque = new GeneratedKeyHolder();
        jdbc.update("""
                INSERT INTO bloque_cuestionario(id_cuestionario, numero_de_bloque,
                                                cantidad_de_preguntas, completo)
                VALUES (:cuestionario, :numero, :cantidad, FALSE)
                """, new MapSqlParameterSource("cuestionario", idCuestionario)
                .addValue("numero", bloque.getNumero_de_bloque())
                .addValue("cantidad", bloque.getCantidad_de_preguntas()),
                claveBloque, new String[]{"id_bloque"});
        Number id = claveBloque.getKey();
        if (id == null) throw new IllegalStateException("No se pudo obtener el ID de bloque.");
        return id.longValue();
    }

    @Override
    public void cerrar(Bloque_cuestionario bloque) {
        int filas = jdbc.update("""
                UPDATE bloque_cuestionario SET completo = TRUE
                WHERE id_bloque = :id AND completo = FALSE
                """, new MapSqlParameterSource("id", bloque.getId_bloque()));
        if (filas != 1) throw new IllegalStateException("El bloque ya estaba cerrado.");
    }
}
