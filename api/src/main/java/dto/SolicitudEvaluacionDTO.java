package dto;

import java.util.List;

public record SolicitudEvaluacionDTO(Integer codigoPuesto, List<CandidatoEvaluacionDTO> candidatos,
                                     String nombre, String descripcion) {
    public SolicitudEvaluacionDTO(Integer codigoPuesto, List<CandidatoEvaluacionDTO> candidatos) {
        this(codigoPuesto, candidatos, null, null);
    }
}
