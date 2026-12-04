
ALTER TABLE cuestionario ADD COLUMN IF NOT EXISTS tiempo_max_activo_segundos INTEGER NOT NULL DEFAULT 604800;
ALTER TABLE cuestionario ADD COLUMN IF NOT EXISTS tiempo_max_segundos INTEGER NOT NULL DEFAULT 7200;
ALTER TABLE cuestionario ADD COLUMN IF NOT EXISTS cantidad_accesos_max INTEGER NOT NULL DEFAULT 5;

UPDATE cuestionario
SET fecha_activacion = COALESCE(fecha_activacion, fecha_inicio, CURRENT_TIMESTAMP)
WHERE fecha_activacion IS NULL AND estado_cuestionario IN ('ACTIVO', 'EN_PROCESO');

ALTER TABLE pregunta_por_cuestionario ADD COLUMN IF NOT EXISTS nombre_pregunta VARCHAR(40);
ALTER TABLE pregunta_por_cuestionario ADD COLUMN IF NOT EXISTS pregunta_texto VARCHAR(500);
ALTER TABLE pregunta_por_cuestionario ADD COLUMN IF NOT EXISTS id_factor_snapshot BIGINT REFERENCES factor(id_factor);
ALTER TABLE pregunta_por_cuestionario ADD COLUMN IF NOT EXISTS id_competencia_snapshot BIGINT REFERENCES competencia(id_competencia);

CREATE TABLE IF NOT EXISTS opcion_por_cuestionario (
    id_pregunta_cuestionario BIGINT NOT NULL REFERENCES pregunta_por_cuestionario(id_pregunta_cuestionario) ON DELETE CASCADE,
    id_item_respuesta BIGINT NOT NULL REFERENCES item_respuesta(id_item_respuesta),
    descripcion VARCHAR(200) NOT NULL,
    ponderacion NUMERIC(10,4) NOT NULL CHECK (ponderacion BETWEEN 0 AND 10),
    PRIMARY KEY (id_pregunta_cuestionario, id_item_respuesta)
);

UPDATE pregunta_por_cuestionario pq
SET nombre_pregunta = p.nombre_pregunta,
    pregunta_texto = p.pregunta,
    id_factor_snapshot = f.id_factor,
    id_competencia_snapshot = f.id_competencia
FROM pregunta p JOIN factor f ON f.id_factor = p.id_factor
WHERE pq.id_pregunta = p.id_pregunta AND pq.pregunta_texto IS NULL;

INSERT INTO opcion_por_cuestionario (id_pregunta_cuestionario, id_item_respuesta, descripcion, ponderacion)
SELECT pq.id_pregunta_cuestionario, i.id_item_respuesta, i.descripcion, pr.ponderacion
FROM pregunta_por_cuestionario pq
JOIN pregunta_item_respuesta pr ON pr.id_pregunta = pq.id_pregunta
JOIN item_respuesta i ON i.id_item_respuesta = pr.id_item_respuesta
ON CONFLICT (id_pregunta_cuestionario, id_item_respuesta) DO NOTHING;

