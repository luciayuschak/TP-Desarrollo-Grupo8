package dto;

import java.util.List;


public record SolicitudEvaluacionDTO(Integer codigoPuesto, List<CandidatoEvaluacionDTO> candidatos) {}
