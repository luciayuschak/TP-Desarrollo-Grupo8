package dto;

import java.math.BigDecimal;

public record AlternativaPreguntaDTO(Long id, Integer orden, String descripcion, BigDecimal ponderacion) {}
