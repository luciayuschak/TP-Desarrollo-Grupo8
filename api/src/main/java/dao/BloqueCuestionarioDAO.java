package dao;

import domain.Bloque_cuestionario;
import java.util.List;

public interface BloqueCuestionarioDAO {
    List<Bloque_cuestionario> buscarBloques(long idCuestionario);
    long guardar(long idCuestionario, Bloque_cuestionario bloque);
    void cerrar(Bloque_cuestionario bloque);
}
