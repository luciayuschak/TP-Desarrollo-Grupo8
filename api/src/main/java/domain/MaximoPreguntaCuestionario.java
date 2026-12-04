package domain;

import java.math.BigDecimal;

public record MaximoPreguntaCuestionario(Long idCuestionario, Long idCompetencia, Long idFactor,
                                        Long idPreguntaCuestionario, BigDecimal maximo) {}
