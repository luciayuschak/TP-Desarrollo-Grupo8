package dto;


public record PreguntaListadoDTO(
        Long idPregunta,
        String competencia,
        String factor,
        String pregunta,
        String nombrePregunta
) {}
