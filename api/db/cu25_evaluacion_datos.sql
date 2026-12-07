BEGIN;

ALTER TABLE evaluacion ADD COLUMN IF NOT EXISTS descripcion TEXT;
ALTER TABLE evaluacion ADD COLUMN IF NOT EXISTS fecha_inicio TIMESTAMP;

UPDATE evaluacion e
SET fecha_inicio = datos.inicio
FROM (
    SELECT id_evaluacion, MIN(LEAST(fecha_activacion, fecha_inicio, fecha_fin)) AS inicio
    FROM cuestionario
    GROUP BY id_evaluacion
) datos
WHERE datos.id_evaluacion = e.id_evaluacion AND e.fecha_inicio IS NULL;

ALTER TABLE evaluacion ALTER COLUMN fecha_inicio SET DEFAULT CURRENT_TIMESTAMP;

COMMIT;
