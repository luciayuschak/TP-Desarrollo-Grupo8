SELECT q.id_cuestionario, q.id_evaluacion, q.nro_candidato, q.estado_cuestionario
FROM cuestionario q
WHERE q.nro_candidato IN (2, 26002)
ORDER BY q.nro_candidato, q.id_cuestionario;

SELECT u.nombre, u.apellido, u.tipo_documento, u.documento,
       c.nro_candidato, q.id_cuestionario, q.estado_cuestionario,
       q.fecha_activacion, q.cantidad_accesos
FROM usuario_sistema u
JOIN candidato c ON c.id_usuario = u.id_usuario
JOIN cuestionario q ON q.nro_candidato = c.nro_candidato
WHERE q.id_cuestionario = 26001;

SELECT q.id_cuestionario,
       (SELECT COUNT(*) FROM bloque_cuestionario b WHERE b.id_cuestionario = q.id_cuestionario) AS bloques,
       (SELECT COUNT(*) FROM pregunta_por_cuestionario pq
           JOIN bloque_cuestionario b ON b.id_bloque = pq.id_bloque
           WHERE b.id_cuestionario = q.id_cuestionario) AS preguntas,
       (SELECT COUNT(*) FROM opcion_por_cuestionario o
           JOIN pregunta_por_cuestionario pq ON pq.id_pregunta_cuestionario = o.id_pregunta_cuestionario
           JOIN bloque_cuestionario b ON b.id_bloque = pq.id_bloque
           WHERE b.id_cuestionario = q.id_cuestionario) AS opciones
FROM cuestionario q WHERE q.id_cuestionario = 26001;

SELECT nro_candidato, COUNT(*) AS cuestionarios_pendientes
FROM cuestionario
WHERE estado_cuestionario IN ('ACTIVO', 'EN_PROCESO')
GROUP BY nro_candidato
HAVING COUNT(*) > 1;

SELECT e.id_evaluacion, e.nombre, e.codigo_puesto,
       (SELECT COUNT(*) FROM evaluacion_candidato ec WHERE ec.id_evaluacion = e.id_evaluacion) AS candidatos_asociados,
       (SELECT COUNT(*) FROM cuestionario q WHERE q.id_evaluacion = e.id_evaluacion) AS cuestionarios
FROM evaluacion e
WHERE e.id_evaluacion = 2000 AND e.nombre = 'Prueba CU026';
