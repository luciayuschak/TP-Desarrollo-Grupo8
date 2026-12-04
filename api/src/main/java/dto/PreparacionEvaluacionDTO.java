package dto;

import java.util.List;

public record PreparacionEvaluacionDTO(PuestoEvaluacionDTO puesto,
                                      List<CandidatoEvaluacionDTO> candidatos) {}
