BEGIN;

CREATE UNIQUE INDEX IF NOT EXISTS uq_tipo_respuesta_nombre_normalizado
    ON tipo_respuesta (lower(btrim(nombre)));
CREATE UNIQUE INDEX IF NOT EXISTS uq_item_respuesta_tipo_orden
    ON item_respuesta (id_tipo_respuesta, orden);
CREATE UNIQUE INDEX IF NOT EXISTS uq_item_respuesta_tipo_descripcion_normalizada
    ON item_respuesta (id_tipo_respuesta, lower(btrim(descripcion)));

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conrelid = 'item_respuesta'::regclass
          AND conname = 'ck_item_respuesta_orden_positivo'
    ) THEN
        ALTER TABLE item_respuesta ADD CONSTRAINT ck_item_respuesta_orden_positivo CHECK (orden > 0);
    END IF;
END $$;

DO $$
BEGIN
    IF EXISTS (
        SELECT id_tipo_respuesta FROM item_respuesta GROUP BY id_tipo_respuesta
        HAVING min(orden) <> 1 OR max(orden) <> count(*)
    ) THEN
        RAISE EXCEPTION 'Hay opciones de respuesta con órdenes no consecutivos. Revisar antes de continuar.';
    END IF;
END $$;

COMMIT;
