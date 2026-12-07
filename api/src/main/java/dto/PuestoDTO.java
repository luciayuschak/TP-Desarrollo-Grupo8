package dto;

import java.util.List;

public record PuestoDTO(Integer codigo, String nombre, String descripcion, Long idEmpresa, String empresa,
                        List<CaracteristicaDTO> caracteristicas) {
    public record CaracteristicaDTO(Long idCompetencia, String nombre, Double ponderacion) {}
}
