package dto;

public record CompetenciaEvaluacionDTO(Long idCompetencia, String nombre,
                                       Double ponderacionRequerida, boolean evaluable) {}
