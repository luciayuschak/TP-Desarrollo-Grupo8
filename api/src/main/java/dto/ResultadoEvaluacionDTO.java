package dto;

import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.List;

public record ResultadoEvaluacionDTO(Long idEvaluacion, String nombreEvaluacion,
                                     String puesto, String empresa,
                                     List<CandidatoEvaluacionDTO> candidatos, BigDecimal puntajeMaximo,
                                     String descripcion, LocalDateTime fechaInicio) {
    public ResultadoEvaluacionDTO(Long idEvaluacion, String nombreEvaluacion, String puesto, String empresa,
                                  List<CandidatoEvaluacionDTO> candidatos, BigDecimal puntajeMaximo) {
        this(idEvaluacion, nombreEvaluacion, puesto, empresa, candidatos, puntajeMaximo, null, null);
    }
}
