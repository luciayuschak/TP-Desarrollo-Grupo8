package dto;

import java.util.List;

public record PreguntaDetalleDTO(Long idPregunta, String competencia, String factor,
        String nombrePregunta, String pregunta, String descripcion, Long idTipoRespuesta,
        List<AlternativaPreguntaDTO> alternativas) {}
