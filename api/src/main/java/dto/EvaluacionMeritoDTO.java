package dto;

import java.time.LocalDateTime;

public record EvaluacionMeritoDTO(Long idEvaluacion, String nombre, String descripcion,
                                  LocalDateTime fechaInicio, LocalDateTime fechaFin) {
    public EvaluacionMeritoDTO(Long idEvaluacion, String nombre) {
        this(idEvaluacion, nombre, null, null, null);
    }
}
