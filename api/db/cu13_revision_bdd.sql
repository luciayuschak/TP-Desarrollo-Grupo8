BEGIN;
SET LOCAL search_path TO public;

LOCK TABLE competencia, caracteristica_puesto, resultado_por_competencia,
    pregunta_por_cuestionario, opcion_por_cuestionario IN SHARE ROW EXCLUSIVE MODE;

ALTER TABLE candidato ADD COLUMN IF NOT EXISTS contacto VARCHAR(40);
ALTER TABLE puesto ADD COLUMN IF NOT EXISTS eliminada BOOLEAN NOT NULL DEFAULT FALSE;

CREATE UNIQUE INDEX IF NOT EXISTS uq_competencia_nombre_normalizado
    ON competencia (lower(btrim(nombre)));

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

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM caracteristica_puesto WHERE ponderacion_competencia NOT BETWEEN 0 AND 10) THEN
        RAISE EXCEPTION 'Hay ponderaciones de puesto fuera de 0..10 que no corresponden al seed conocido. Revisar antes de migrar.';
    END IF;
    IF EXISTS (SELECT 1 FROM resultado_por_competencia WHERE puntaje_obtenido NOT BETWEEN 0 AND 10) THEN
        RAISE EXCEPTION 'Hay resultados por competencia fuera de 0..10 que no corresponden al seed conocido. Revisar antes de migrar.';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conrelid = 'caracteristica_puesto'::regclass
                   AND conname = 'ck_caracteristica_ponderacion_cu09') THEN
        ALTER TABLE caracteristica_puesto ADD CONSTRAINT ck_caracteristica_ponderacion_cu09
            CHECK (ponderacion_competencia BETWEEN 0 AND 10);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conrelid = 'resultado_por_competencia'::regclass
                   AND conname = 'ck_resultado_competencia_escala') THEN
        ALTER TABLE resultado_por_competencia ADD CONSTRAINT ck_resultado_competencia_escala
            CHECK (puntaje_obtenido BETWEEN 0 AND 10);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conrelid = 'pregunta_por_cuestionario'::regclass
                   AND conname = 'fk_respuesta_opcion_historica') THEN
        ALTER TABLE pregunta_por_cuestionario ADD CONSTRAINT fk_respuesta_opcion_historica
            FOREIGN KEY (id_pregunta_cuestionario, id_respuesta_seleccionada)
            REFERENCES opcion_por_cuestionario(id_pregunta_cuestionario, id_item_respuesta);
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = 'public'
               AND table_name = 'pregunta_por_cuestionario' AND column_name = 'ponderacion_obtenida') THEN
        IF EXISTS (
            SELECT 1 FROM pregunta_por_cuestionario pq
            LEFT JOIN opcion_por_cuestionario op
              ON op.id_pregunta_cuestionario = pq.id_pregunta_cuestionario
             AND op.id_item_respuesta = pq.id_respuesta_seleccionada
            WHERE pq.ponderacion_obtenida IS DISTINCT FROM op.ponderacion
        ) THEN
            RAISE EXCEPTION 'Hay puntajes históricos distintos a sus opciones seleccionadas. Revisar antes de quitar la columna redundante.';
        END IF;
        ALTER TABLE pregunta_por_cuestionario DROP COLUMN ponderacion_obtenida;
    END IF;
END $$;

ALTER TABLE caracteristica_puesto VALIDATE CONSTRAINT ck_caracteristica_ponderacion_cu09;

-- Repara secuencias de las tablas que admitieron seeds con IDs explícitos.
-- RESTART es transaccional y no retrocede una secuencia ya adelantada.
DO $$
DECLARE
    entrada record;
    secuencia regclass;
    maximo bigint;
    siguiente bigint;
    ultimo bigint;
    utilizada boolean;
BEGIN
    FOR entrada IN SELECT * FROM (VALUES
        ('competencia','id_competencia'), ('factor','id_factor'),
        ('tipo_respuesta','id_tipo_respuesta'), ('item_respuesta','id_item_respuesta'),
        ('pregunta','id_pregunta'), ('empresa','id_empresa'), ('usuario_sistema','id_usuario'),
        ('evaluacion','id_evaluacion'), ('cuestionario','id_cuestionario'),
        ('bloque_cuestionario','id_bloque'), ('pregunta_por_cuestionario','id_pregunta_cuestionario'),
        ('resultado_por_competencia','id_resultado_competencia')) AS t(tabla, columna)
    LOOP
        secuencia := pg_get_serial_sequence(format('public.%I', entrada.tabla), entrada.columna)::regclass;
        IF secuencia IS NULL THEN CONTINUE; END IF;
        EXECUTE format('LOCK TABLE public.%I IN SHARE ROW EXCLUSIVE MODE', entrada.tabla);
        EXECUTE format('SELECT MAX(%I) FROM public.%I', entrada.columna, entrada.tabla) INTO maximo;
        EXECUTE format('SELECT last_value, is_called FROM %s', secuencia) INTO ultimo, utilizada;
        siguiente := GREATEST(COALESCE(maximo, 0) + 1, ultimo + CASE WHEN utilizada THEN 1 ELSE 0 END);
        EXECUTE format('ALTER SEQUENCE %s RESTART WITH %s', secuencia, siguiente);
    END LOOP;
END $$;

COMMIT;
