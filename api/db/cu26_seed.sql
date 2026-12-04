
BEGIN;

DO $$
DECLARE
    preguntas_validas INTEGER;
    opciones_validas INTEGER;
BEGIN
    IF EXISTS (
        SELECT 1 FROM usuario_sistema
        WHERE (id_usuario = 26002 OR (tipo_documento = 'DNI' AND documento = '40260026'))
          AND NOT (id_usuario = 26002 AND tipo_documento = 'DNI'
                   AND documento = '40260026' AND nombre = 'PRUEBA' AND apellido = 'CU26')
    ) THEN
        RAISE EXCEPTION 'CU026 demo: el usuario 26002 o el DNI 40260026 pertenece a otra persona.';
    END IF;
    IF EXISTS (
        SELECT 1 FROM candidato
        WHERE (nro_candidato = 26002 OR id_usuario = 26002)
          AND NOT (nro_candidato = 26002 AND id_usuario = 26002)
    ) THEN
        RAISE EXCEPTION 'CU026 demo: el candidato 26002 o su usuario ya está asignado a otro candidato.';
    END IF;
    IF EXISTS (
        SELECT 1 FROM evaluacion
        WHERE id_evaluacion = 26000
          AND NOT (codigo_puesto = 100 AND nombre = 'Prueba CU026 independiente')
    ) THEN
        RAISE EXCEPTION 'CU026 demo: la evaluación 26000 ya tiene otro contenido.';
    END IF;
    IF EXISTS (
        SELECT 1 FROM cuestionario
        WHERE id_cuestionario = 26001
          AND NOT (id_evaluacion = 26000 AND nro_candidato = 26002)
    ) THEN
        RAISE EXCEPTION 'CU026 demo: el cuestionario 26001 pertenece a otro candidato o evaluación.';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM puesto WHERE codigo = 100) THEN
        RAISE EXCEPTION 'CU026 demo: falta el puesto 100; cargar primero cu28_seed.sql.';
    END IF;

    INSERT INTO usuario_sistema(id_usuario, nombre, apellido, tipo_documento, documento)
    VALUES (26002, 'PRUEBA', 'CU26', 'DNI', '40260026')
    ON CONFLICT (id_usuario) DO NOTHING;

    INSERT INTO candidato(nro_candidato, id_usuario)
    VALUES (26002, 26002)
    ON CONFLICT (nro_candidato) DO NOTHING;

    INSERT INTO evaluacion(id_evaluacion, codigo_puesto, nombre)
    VALUES (26000, 100, 'Prueba CU026 independiente')
    ON CONFLICT (id_evaluacion) DO NOTHING;

    INSERT INTO evaluacion_candidato(id_evaluacion, nro_candidato)
    VALUES (26000, 26002)
    ON CONFLICT (id_evaluacion, nro_candidato) DO NOTHING;

    IF NOT EXISTS (SELECT 1 FROM cuestionario WHERE id_cuestionario = 26001) THEN
        WITH esperadas(nombre, factor) AS (
            VALUES ('J1', 'Sintaxis'), ('J3', 'Sintaxis'),
                   ('J2', 'Colecciones'), ('J4', 'Colecciones'),
                   ('A1', 'Comunicación'), ('A2', 'Comunicación')
        )
        SELECT COUNT(*) INTO preguntas_validas
        FROM esperadas e
        JOIN factor f ON f.nombre = e.factor
        JOIN pregunta p ON p.id_factor = f.id_factor
                       AND p.nombre_pregunta = e.nombre AND NOT p.eliminada;
        IF preguntas_validas <> 6 THEN
            RAISE EXCEPTION 'CU026 demo: se esperaban 6 preguntas evaluables y se encontraron %.', preguntas_validas;
        END IF;

        WITH esperadas(nombre, factor) AS (
            VALUES ('J1', 'Sintaxis'), ('J3', 'Sintaxis'),
                   ('J2', 'Colecciones'), ('J4', 'Colecciones'),
                   ('A1', 'Comunicación'), ('A2', 'Comunicación')
        ), catalogo AS (
            SELECT p.id_pregunta, p.id_tipo_respuesta
            FROM esperadas e
            JOIN factor f ON f.nombre = e.factor
            JOIN pregunta p ON p.id_factor = f.id_factor
                           AND p.nombre_pregunta = e.nombre AND NOT p.eliminada
        )
        SELECT COUNT(*) INTO opciones_validas
        FROM catalogo c
        WHERE (SELECT COUNT(*) FROM pregunta_item_respuesta pr
               WHERE pr.id_pregunta = c.id_pregunta) >= 2
          AND (SELECT COUNT(*) FROM pregunta_item_respuesta pr
               WHERE pr.id_pregunta = c.id_pregunta) =
              (SELECT COUNT(*) FROM item_respuesta i
               WHERE i.id_tipo_respuesta = c.id_tipo_respuesta)
          AND (SELECT SUM(pr.ponderacion) FROM pregunta_item_respuesta pr
               WHERE pr.id_pregunta = c.id_pregunta) = 10;
        IF opciones_validas <> 6 THEN
            RAISE EXCEPTION 'CU026 demo: algunas preguntas no tienen todas las opciones o ponderación total 10. Revisar cu25_seed.sql.';
        END IF;

        IF EXISTS (
            SELECT 1 FROM cuestionario
            WHERE nro_candidato = 26002
              AND estado_cuestionario IN ('ACTIVO', 'EN_PROCESO')
        ) THEN
            RAISE EXCEPTION 'CU026 demo: el candidato 26002 ya tiene otro cuestionario pendiente.';
        END IF;

        INSERT INTO cuestionario(
            id_cuestionario, id_evaluacion, nro_candidato, estado_cuestionario,
            fecha_activacion, hash_clave_ingreso,
            tiempo_max_activo_segundos, tiempo_max_segundos, cantidad_accesos_max
        )
        VALUES (
            26001, 26000, 26002, 'ACTIVO', CURRENT_TIMESTAMP,
            'PBKDF2WithHmacSHA256:160000:tSAG7yYc9lGNnKeH7x8cXA==:9Ukjcfb2W9gZ723dDQpVkTr2ISgsdVPJKDd34GpAv4s=',
            604800, 7200, 5
        );

        INSERT INTO bloque_cuestionario(id_cuestionario, numero_de_bloque, cantidad_de_preguntas)
        VALUES (26001, 1, 2), (26001, 2, 2), (26001, 3, 2);

        WITH esperadas(nombre, factor) AS (
            VALUES ('J1', 'Sintaxis'), ('J3', 'Sintaxis'),
                   ('J2', 'Colecciones'), ('J4', 'Colecciones'),
                   ('A1', 'Comunicación'), ('A2', 'Comunicación')
        ), ordenadas AS (
            SELECT p.id_pregunta,
                   ROW_NUMBER() OVER (ORDER BY f.id_factor, p.id_pregunta) AS numero
            FROM esperadas e
            JOIN factor f ON f.nombre = e.factor
            JOIN pregunta p ON p.id_factor = f.id_factor
                           AND p.nombre_pregunta = e.nombre AND NOT p.eliminada
        )
        INSERT INTO pregunta_por_cuestionario(id_bloque, id_pregunta, orden_en_bloque)
        SELECT b.id_bloque, o.id_pregunta, ((o.numero - 1) % 2 + 1)::INTEGER
        FROM ordenadas o
        JOIN bloque_cuestionario b ON b.id_cuestionario = 26001
          AND b.numero_de_bloque = ((o.numero - 1) / 2 + 1)
        ORDER BY o.numero;

        UPDATE pregunta_por_cuestionario pq
        SET nombre_pregunta = p.nombre_pregunta,
            pregunta_texto = p.pregunta,
            id_factor_snapshot = f.id_factor,
            id_competencia_snapshot = f.id_competencia
        FROM pregunta p
        JOIN factor f ON f.id_factor = p.id_factor,
             bloque_cuestionario b
        WHERE pq.id_pregunta = p.id_pregunta
          AND pq.id_bloque = b.id_bloque
          AND b.id_cuestionario = 26001;

        INSERT INTO opcion_por_cuestionario(
            id_pregunta_cuestionario, id_item_respuesta, descripcion, ponderacion
        )
        SELECT pq.id_pregunta_cuestionario, i.id_item_respuesta,
               i.descripcion, pr.ponderacion
        FROM bloque_cuestionario b
        JOIN pregunta_por_cuestionario pq ON pq.id_bloque = b.id_bloque
        JOIN pregunta_item_respuesta pr ON pr.id_pregunta = pq.id_pregunta
        JOIN item_respuesta i ON i.id_item_respuesta = pr.id_item_respuesta
        WHERE b.id_cuestionario = 26001;
    ELSE
        RAISE NOTICE 'CU026 demo: ya existe el cuestionario 26001. No se modifica su progreso.';
    END IF;

    IF (SELECT COUNT(*) FROM bloque_cuestionario WHERE id_cuestionario = 26001) <> 3
       OR (SELECT COUNT(*) FROM pregunta_por_cuestionario pq
           JOIN bloque_cuestionario b ON b.id_bloque = pq.id_bloque
           WHERE b.id_cuestionario = 26001) <> 6
       OR (SELECT COUNT(*) FROM opcion_por_cuestionario opc
           JOIN pregunta_por_cuestionario pq ON pq.id_pregunta_cuestionario = opc.id_pregunta_cuestionario
           JOIN bloque_cuestionario b ON b.id_bloque = pq.id_bloque
           WHERE b.id_cuestionario = 26001) <> 12 THEN
        RAISE EXCEPTION 'CU026 demo: estructura de prueba incompleta. Revisar los bloques, preguntas y opciones del cuestionario 26001.';
    END IF;

    RAISE NOTICE 'CU026 demo listo: DNI 40260026, clave PRUEBA12, cuestionario 26001.';
END
$$;

COMMIT;
