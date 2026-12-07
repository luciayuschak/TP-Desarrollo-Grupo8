package dto;

import java.util.List;

public record ModificarPreguntaDTO(String nombrePregunta, String pregunta, String descripcion,
        Long idTipoRespuesta, List<PonderacionItemDTO> ponderaciones) {}
