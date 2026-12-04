package dto;

import java.util.List;

public record SolicitudMeritoDTO(Integer codigoPuesto, boolean todas,
                                List<Long> idsEvaluacion, String emitidoPor) {

    public SolicitudMeritoDTO(Integer codigoPuesto, boolean todas, List<Long> idsEvaluacion) {
        this(codigoPuesto, todas, idsEvaluacion, null);
    }
}
