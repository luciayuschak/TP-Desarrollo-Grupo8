package dto;

import java.util.List;


public record ResultadoEvaluacionDTO(Long idEvaluacion, String nombreEvaluacion,
                                     String puesto, String empresa,
                                     List<CandidatoEvaluacionDTO> candidatos, java.math.BigDecimal puntajeMaximo) {}
