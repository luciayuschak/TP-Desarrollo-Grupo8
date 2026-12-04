package dto;

import java.util.List;

public record PuestoEvaluacionDTO(Integer codigo, String nombre, String empresa,
                                 List<CompetenciaEvaluacionDTO> competencias) {}
