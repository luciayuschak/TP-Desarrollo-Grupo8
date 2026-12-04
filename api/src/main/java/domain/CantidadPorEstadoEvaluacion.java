package domain;

public record CantidadPorEstadoEvaluacion(Integer codigoPuesto, Long idEvaluacion,
                                          Enum_estado_cuestionario estado, int cantidad) {}
