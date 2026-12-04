package dao;

import domain.Caracteristica_puesto;
import java.util.List;

public interface CaracteristicaPuestoDAO {
    List<Caracteristica_puesto> buscarCaracteristicas(Integer codigoPuesto);
}
