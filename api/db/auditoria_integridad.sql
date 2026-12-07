-- Ejecutar en deso. Solo consultas, no modifica datos.
-- Una fila por nombre duplicado; debe estar vacío.
SELECT lower(btrim(nombre)) AS nombre, count(*) AS cantidad
FROM public.competencia GROUP BY 1 HAVING count(*) > 1;

SELECT lower(btrim(nombre)) AS nombre, count(*) AS cantidad
FROM public.puesto GROUP BY 1 HAVING count(*) > 1;

SELECT * FROM public.caracteristica_puesto WHERE ponderacion_competencia NOT BETWEEN 0 AND 10;
SELECT * FROM public.resultado_por_competencia WHERE puntaje_obtenido NOT BETWEEN 0 AND 10;

-- Las opciones de una pregunta deben pertenecer a su tipo de respuesta.
SELECT pr.id_pregunta, pr.id_item_respuesta
FROM public.pregunta_item_respuesta pr JOIN public.pregunta p USING (id_pregunta)
JOIN public.item_respuesta i USING (id_item_respuesta)
WHERE p.id_tipo_respuesta <> i.id_tipo_respuesta;

-- Preguntas activas con catálogo incompleto o suma distinta de 10.
SELECT p.id_pregunta, p.nombre_pregunta, count(pr.id_item_respuesta) AS opciones,
       COALESCE(sum(pr.ponderacion),0) AS total
FROM public.pregunta p LEFT JOIN public.pregunta_item_respuesta pr USING(id_pregunta)
WHERE NOT p.eliminada GROUP BY p.id_pregunta, p.nombre_pregunta, p.id_tipo_respuesta
HAVING count(pr.id_item_respuesta) < 2 OR COALESCE(sum(pr.ponderacion),0) <> 10
    OR count(pr.id_item_respuesta) <> (SELECT count(*) FROM public.item_respuesta i
                                      WHERE i.id_tipo_respuesta = p.id_tipo_respuesta);

-- Selecciones sin opción histórica correspondiente.
SELECT pq.id_pregunta_cuestionario, pq.id_respuesta_seleccionada
FROM public.pregunta_por_cuestionario pq LEFT JOIN public.opcion_por_cuestionario op
  ON op.id_pregunta_cuestionario = pq.id_pregunta_cuestionario AND op.id_item_respuesta = pq.id_respuesta_seleccionada
WHERE pq.id_respuesta_seleccionada IS NOT NULL AND op.id_item_respuesta IS NULL;

-- Cantidad esperada vs. preguntas persistidas; no se cambia el estado del bloque.
SELECT b.id_bloque, b.cantidad_de_preguntas, count(pq.id_pregunta_cuestionario) AS cantidad_real
FROM public.bloque_cuestionario b LEFT JOIN public.pregunta_por_cuestionario pq USING(id_bloque)
GROUP BY b.id_bloque, b.cantidad_de_preguntas
HAVING b.cantidad_de_preguntas <> count(pq.id_pregunta_cuestionario);

-- Datos históricos no recuperables automáticamente. No se inventan fechas ni descripciones.
SELECT id_evaluacion, nombre, descripcion, fecha_inicio FROM public.evaluacion
WHERE descripcion IS NULL OR fecha_inicio IS NULL;

SELECT id_competencia, nombre FROM public.competencia WHERE descripcion IS NULL OR btrim(descripcion) = '';

SELECT id_pregunta_cuestionario, id_pregunta FROM public.pregunta_por_cuestionario
WHERE id_factor_snapshot IS NULL OR id_competencia_snapshot IS NULL OR pregunta_texto IS NULL;
