package dao;

import domain.Puesto;
import java.util.List;

public interface PuestoDAO {
    List<Puesto> buscar(Integer codigo, String nombre, String empresa);
    List<Puesto> listarOpciones();
    boolean existeCodigo(Integer codigo);
    boolean existeNombre(String nombre);
    void guardar(Puesto puesto);
}
