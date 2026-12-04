package dto;

import java.time.LocalDateTime;

public record DetalleMeritoDTO(
        Long idEvaluacion, String evaluacion, Integer nroCandidato,
        String tipoDocumento, String documento, String apellido, String nombre,
        String estadoCuestionario, String grupo, Double puntajeObtenido, Double puntajeMaximo,
        LocalDateTime fechaInicio, LocalDateTime fechaFin,
        LocalDateTime fechaUltimoIngreso, Integer cantidadAccesos
) {}
