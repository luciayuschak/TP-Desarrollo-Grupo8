BEGIN;

UPDATE caracteristica_puesto cp
SET ponderacion_competencia = demo.ponderacion / 10.0
FROM (VALUES ('Programación Java', 60), ('Trabajo en equipo', 50)) AS demo(nombre, ponderacion)
JOIN competencia c ON c.nombre = demo.nombre
JOIN puesto p ON p.codigo = 100 AND p.nombre = 'Desarrollador Java'
JOIN empresa e ON e.id_empresa = p.id_empresa AND e.nombre = 'Empresa Demo'
WHERE cp.codigo_puesto = p.codigo AND cp.id_competencia = c.id_competencia
  AND cp.ponderacion_competencia = demo.ponderacion;

UPDATE resultado_por_competencia r
SET puntaje_obtenido = demo.puntaje / 10.0
FROM (VALUES (10001, 1001, 'Programación Java', 80), (10001, 1001, 'Trabajo en equipo', 70),
             (10002, 1001, 'Programación Java', 70), (10002, 1001, 'Trabajo en equipo', 45),
             (10007, 1002, 'Programación Java', 90), (10007, 1002, 'Trabajo en equipo', 85),
             (10008, 1002, 'Programación Java', 75), (10008, 1002, 'Trabajo en equipo', 65))
     AS demo(cuestionario, evaluacion, competencia, puntaje)
JOIN competencia c ON c.nombre = demo.competencia
JOIN cuestionario q ON q.id_cuestionario = demo.cuestionario AND q.id_evaluacion = demo.evaluacion
JOIN evaluacion ev ON ev.id_evaluacion = q.id_evaluacion AND ev.codigo_puesto = 100
WHERE r.id_cuestionario = q.id_cuestionario AND r.id_competencia = c.id_competencia
  AND r.puntaje_obtenido = demo.puntaje;

COMMIT;
