package dao;

import java.io.Serializable;
import java.util.Objects;

public class CaracteristicaClave implements Serializable {
    public Integer codigoPuesto;
    public Long idCompetencia;
    public CaracteristicaClave() {}
    @Override public boolean equals(Object otro) {
        return otro instanceof CaracteristicaClave clave && Objects.equals(codigoPuesto, clave.codigoPuesto) && Objects.equals(idCompetencia, clave.idCompetencia);
    }
    @Override public int hashCode() { return Objects.hash(codigoPuesto, idCompetencia); }
}
