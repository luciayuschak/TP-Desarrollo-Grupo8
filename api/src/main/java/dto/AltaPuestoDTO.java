package dto;

import java.math.BigDecimal;
import java.util.List;

public record AltaPuestoDTO(Integer codigo, String nombre, String descripcion, Long idEmpresa,
                            List<CaracteristicaDTO> caracteristicas) {
    public record CaracteristicaDTO(Long idCompetencia, BigDecimal ponderacion) {}
}
