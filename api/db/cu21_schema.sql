
ALTER TABLE pregunta DROP CONSTRAINT IF EXISTS chk_cu21_texto_largo;
ALTER TABLE pregunta ALTER COLUMN pregunta TYPE VARCHAR(500);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_cu21_nombre_largo'
                   AND conrelid = 'pregunta'::regclass) THEN
        ALTER TABLE pregunta ADD CONSTRAINT chk_cu21_nombre_largo
            CHECK (char_length(btrim(nombre_pregunta)) BETWEEN 1 AND 40);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_cu21_texto_largo'
                   AND conrelid = 'pregunta'::regclass) THEN
        ALTER TABLE pregunta ADD CONSTRAINT chk_cu21_texto_largo
            CHECK (char_length(btrim(pregunta)) BETWEEN 1 AND 500);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_cu21_descripcion_largo'
                   AND conrelid = 'pregunta'::regclass) THEN
        ALTER TABLE pregunta ADD CONSTRAINT chk_cu21_descripcion_largo
            CHECK (descripcion IS NULL OR char_length(btrim(descripcion)) <= 400);
    END IF;
END
$$;

CREATE TABLE IF NOT EXISTS pregunta_item_respuesta (
    id_pregunta BIGINT NOT NULL REFERENCES pregunta(id_pregunta) ON DELETE CASCADE,
    id_item_respuesta BIGINT NOT NULL REFERENCES item_respuesta(id_item_respuesta),
    ponderacion NUMERIC NOT NULL CHECK (ponderacion >= 0 AND ponderacion <= 10),
    PRIMARY KEY (id_pregunta, id_item_respuesta)
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_cu21_pregunta_nombre_activa
    ON pregunta(id_factor, LOWER(BTRIM(nombre_pregunta)))
    WHERE eliminada = FALSE;

CREATE UNIQUE INDEX IF NOT EXISTS uq_cu21_pregunta_texto_activa
    ON pregunta(id_factor, LOWER(BTRIM(pregunta)))
    WHERE eliminada = FALSE;

