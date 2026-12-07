package dao;

import domain.Caracteristica_puesto;
import java.util.List;

public interface CaracteristicaPuestoDAO {
    List<Caracteristica_puesto> buscarCaracteristicas(Integer codigoPuesto);
    void guardar(Integer codigoPuesto, Caracteristica_puesto caracteristica);
}
