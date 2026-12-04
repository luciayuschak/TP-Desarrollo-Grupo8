package dto;

import java.time.LocalDate;
import java.util.List;

public record OrdenMeritoDTO(PuestoListadoDTO puesto,
                             List<EvaluacionMeritoDTO> evaluaciones,
                             List<DetalleMeritoDTO> candidatos,
                             LocalDate fechaEmision,
                             String emitidoPor) {}
