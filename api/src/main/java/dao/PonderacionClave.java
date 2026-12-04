package dao;

import java.io.Serializable;
import java.util.Objects;

public class PonderacionClave implements Serializable {
    public Long idPregunta;
    public Long idItem;
    public PonderacionClave() {}
    @Override public boolean equals(Object otro) {
        return otro instanceof PonderacionClave clave && Objects.equals(idPregunta, clave.idPregunta) && Objects.equals(idItem, clave.idItem);
    }
    @Override public int hashCode() { return Objects.hash(idPregunta, idItem); }
}
