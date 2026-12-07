package dto;

import java.math.BigDecimal;
import java.util.List;

public record AltaOpcionRespuestaDTO(String nombre, String descripcion, List<Alternativa> opciones) {
    public record Alternativa(BigDecimal orden, String descripcion) {}
}
