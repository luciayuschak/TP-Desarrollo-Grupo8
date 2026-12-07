BEGIN;

CREATE UNIQUE INDEX IF NOT EXISTS uq_puesto_nombre_normalizado
    ON puesto (lower(btrim(nombre)));

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint
                   WHERE conrelid = 'caracteristica_puesto'::regclass
                     AND conname = 'ck_caracteristica_ponderacion_cu09') THEN
        ALTER TABLE caracteristica_puesto ADD CONSTRAINT ck_caracteristica_ponderacion_cu09
            CHECK (ponderacion_competencia BETWEEN 0 AND 10) NOT VALID;
    END IF;
END $$;

COMMIT;
