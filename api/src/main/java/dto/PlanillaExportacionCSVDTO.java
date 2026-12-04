package dto;

import java.time.LocalDateTime;


public record PlanillaExportacionCSVDTO(Integer nroCandidato, String apellido, String nombre,
                                        String tipoDocumento, String documento, Long codigoCompetencia,
                                        double resultado, String nombrePuesto, Integer codigoPuesto,
                                        LocalDateTime fechaFinalizacion) {}
