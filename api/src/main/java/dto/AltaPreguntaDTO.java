package dto;

import java.util.List;

public record AltaPreguntaDTO(
        Long idCompetencia,
        Long idFactor,
        String nombrePregunta,
        String pregunta,
        String descripcion,
        Long idTipoRespuesta,
        List<PonderacionItemDTO> ponderaciones) {}
