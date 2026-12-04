UPDATE caracteristica_puesto
SET ponderacion_competencia = ponderacion_competencia / 10
WHERE codigo_puesto = 100 AND ponderacion_competencia > 10;
UPDATE resultado_por_competencia
SET puntaje_obtenido = puntaje_obtenido / 10
WHERE id_cuestionario IN (10001, 10002, 10007, 10008)
  AND puntaje_obtenido > 10;
