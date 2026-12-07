BEGIN;

LOCK TABLE public.factor IN SHARE ROW EXCLUSIVE MODE;

ALTER TABLE public.factor ADD COLUMN IF NOT EXISTS nro_orden INTEGER;

WITH existentes AS (
    SELECT id_competencia, MAX(nro_orden) AS ultimo
    FROM public.factor GROUP BY id_competencia
), pendientes AS (
    SELECT f.id_factor, COALESCE(e.ultimo, 0) + ROW_NUMBER() OVER (
        PARTITION BY f.id_competencia ORDER BY f.id_factor
    ) AS nro_orden
    FROM public.factor f JOIN existentes e USING (id_competencia)
    WHERE f.nro_orden IS NULL
)
UPDATE public.factor f SET nro_orden = p.nro_orden
FROM pendientes p WHERE f.id_factor = p.id_factor;

ALTER TABLE public.factor ALTER COLUMN nro_orden SET NOT NULL;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conrelid = 'public.factor'::regclass
        AND conname = 'ck_factor_nro_orden_positivo'
    ) THEN
        ALTER TABLE public.factor ADD CONSTRAINT ck_factor_nro_orden_positivo CHECK (nro_orden > 0);
    END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uq_factor_nombre_normalizado
    ON public.factor (lower(btrim(nombre)));
CREATE UNIQUE INDEX IF NOT EXISTS uq_factor_competencia_orden
    ON public.factor (id_competencia, nro_orden);

COMMIT;
