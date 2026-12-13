-- DESO 2026 - Grupo 8
-- 02_poblar_bdd.sql
-- Ejecutar despues de 01_creacion_bdd.sql o sobre el esquema final ya instalado.
-- No ejecutar 01_creacion_bdd.sql sobre una base existente.
-- Carga adicional: 2 empresas, 3 puestos, 4 competencias, 8 factores,
-- 32 preguntas, 10 candidatos, 1 evaluacion y 8 cuestionarios.
-- PostgreSQL / deso. Ejecutar sobre el esquema FINAL ya migrado, con la aplicación detenida.
-- Datos ficticios, adicionales a los existentes. No borra ni sobrescribe registros.
-- Repetir no reinicia el progreso. Los candidatos de la carga se identifican con 910001..910010.
BEGIN;
SET LOCAL search_path TO public;
SET LOCAL TIME ZONE 'America/Argentina/Cordoba';
LOCK TABLE empresa, puesto, competencia, factor, tipo_respuesta, item_respuesta, pregunta,
    pregunta_item_respuesta, usuario_sistema, candidato, caracteristica_puesto, evaluacion,
    evaluacion_candidato, cuestionario, bloque_cuestionario, pregunta_por_cuestionario,
    opcion_por_cuestionario, resultado_por_competencia IN SHARE ROW EXCLUSIVE MODE;

DO $demo$
DECLARE
    r record;
    s record;
    secuencia regclass;
    maximo bigint;
    ultimo bigint;
    utilizada boolean;
    empresa_id bigint;
    otra_empresa_id bigint;
    tipo_id bigint;
    tipo_frecuencia bigint;
    usuario_id bigint;
    pregunta_id bigint;
    evaluacion_id bigint;
    cuestionario_id bigint;
    bloque_id bigint;
    preguntas_ids bigint[];
    pregunta_actual bigint;
    posicion integer;
    n integer;
    estado text;
    activacion timestamp;
    inicio timestamp;
    fin timestamp;
    ultimo_ingreso timestamp;
    accesos integer;
    completo boolean;
    ahora timestamp := LOCALTIMESTAMP;
    -- Hash PBKDF2 de PRUEBA12, utilizado exclusivamente en datos ficticios.
    hash_demo constant text := 'PBKDF2WithHmacSHA256:160000:tSAG7yYc9lGNnKeH7x8cXA==:9Ukjcfb2W9gZ723dDQpVkTr2ISgsdVPJKDd34GpAv4s=';
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema='public' AND table_name='pregunta_por_cuestionario'
                     AND column_name='id_competencia_snapshot')
       OR EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema='public' AND table_name='pregunta_por_cuestionario'
                     AND column_name='ponderacion_obtenida') THEN
        RAISE EXCEPTION 'Esquema no actualizado: instalar 01_creacion_bdd.sql en una base nueva o completar las migraciones en la base existente.';
    END IF;
    IF EXISTS (SELECT 1 FROM empresa WHERE nombre='DEMO FINAL - TECNOLOGIA') THEN
        IF (SELECT count(*) FROM puesto WHERE codigo IN (9101,9102,9103)
            AND nombre LIKE 'DEMO FINAL - %') = 3
           AND (SELECT count(*) FROM candidato c JOIN usuario_sistema u USING(id_usuario)
                WHERE c.nro_candidato BETWEEN 910001 AND 910010
                  AND u.documento = (99000000 + c.nro_candidato - 910000)::text) = 10
           AND EXISTS (SELECT 1 FROM evaluacion WHERE codigo_puesto=9101 AND nombre='DEMO FINAL - EVALUACION MIXTA') THEN
            RAISE NOTICE 'La carga DEMO FINAL ya existe. No se modifica ningún dato ni progreso.';
            RETURN;
        END IF;
        RAISE EXCEPTION 'Hay datos DEMO FINAL parciales o modificados. No se sobrescribe nada.';
    END IF;
    IF EXISTS (SELECT 1 FROM empresa WHERE nombre LIKE 'DEMO FINAL - %')
       OR EXISTS (SELECT 1 FROM puesto WHERE codigo IN (9101,9102,9103) OR nombre LIKE 'DEMO FINAL - %')
       OR EXISTS (SELECT 1 FROM competencia WHERE id_competencia BETWEEN 91001 AND 91004 OR nombre LIKE 'DEMO FINAL - %')
       OR EXISTS (SELECT 1 FROM factor WHERE id_factor BETWEEN 91101 AND 91108 OR nombre LIKE 'DEMO FINAL - %')
       OR EXISTS (SELECT 1 FROM tipo_respuesta WHERE nombre LIKE 'DEMO FINAL - %')
       OR EXISTS (SELECT 1 FROM candidato WHERE nro_candidato BETWEEN 910001 AND 910010)
       OR EXISTS (SELECT 1 FROM usuario_sistema WHERE tipo_documento='DNI' AND documento IN
            (SELECT (99000000 + g)::text FROM generate_series(1,10) g)) THEN
        RAISE EXCEPTION 'Colisión con datos reservados para DEMO FINAL. No se modificó la base.';
    END IF;

    -- Los seeds previos pueden haber utilizado identificadores explícitos. Sincronizar sin retroceder.
    FOR r IN SELECT * FROM (VALUES
        ('empresa','id_empresa'),('competencia','id_competencia'),('factor','id_factor'),
        ('tipo_respuesta','id_tipo_respuesta'),('item_respuesta','id_item_respuesta'),
        ('pregunta','id_pregunta'),('usuario_sistema','id_usuario'),('evaluacion','id_evaluacion'),
        ('cuestionario','id_cuestionario'),('bloque_cuestionario','id_bloque'),
        ('pregunta_por_cuestionario','id_pregunta_cuestionario'),
        ('resultado_por_competencia','id_resultado_competencia')) AS t(tabla,columna)
    LOOP
        secuencia := pg_get_serial_sequence(format('public.%I',r.tabla),r.columna)::regclass;
        IF secuencia IS NULL THEN RAISE EXCEPTION 'Falta secuencia para %.%',r.tabla,r.columna; END IF;
        EXECUTE format('SELECT MAX(%I) FROM public.%I',r.columna,r.tabla) INTO maximo;
        EXECUTE format('SELECT last_value,is_called FROM %s',secuencia) INTO ultimo,utilizada;
        EXECUTE format('ALTER SEQUENCE %s RESTART WITH %s',secuencia,
          GREATEST(COALESCE(maximo,0)+1,ultimo+CASE WHEN utilizada THEN 1 ELSE 0 END));
    END LOOP;

    INSERT INTO empresa(nombre,nro_contacto,email) VALUES
       ('DEMO FINAL - TECNOLOGIA',NULL,'tecnologia@example.test') RETURNING id_empresa INTO empresa_id;
    INSERT INTO empresa(nombre,nro_contacto,email) VALUES
       ('DEMO FINAL - SERVICIOS',NULL,'servicios@example.test') RETURNING id_empresa INTO otra_empresa_id;
    INSERT INTO puesto(codigo,id_empresa,nombre,descripcion,eliminada) VALUES
       (9101,empresa_id,'DEMO FINAL - DESARROLLADOR JAVA','Puesto para probar evaluación técnica y colaboración.',FALSE),
       (9102,empresa_id,'DEMO FINAL - ANALISTA DE DATOS','Puesto para probar SQL y resolución de problemas.',FALSE),
       (9103,otra_empresa_id,'DEMO FINAL - SOPORTE TECNICO','Puesto para probar comunicación y resolución de problemas.',FALSE);

    INSERT INTO competencia(id_competencia,nombre,descripcion,eliminada) VALUES
       (91001,'DEMO FINAL - JAVA','Conocimientos de programación orientada a objetos y colecciones.',FALSE),
       (91002,'DEMO FINAL - COLABORACION','Comunicación y trabajo en equipo.',FALSE),
       (91003,'DEMO FINAL - DATOS','Consultas SQL e integridad de datos.',FALSE),
       (91004,'DEMO FINAL - RESOLUCION','Análisis de problemas y priorización.',FALSE);
    INSERT INTO factor(id_factor,id_competencia,nombre,descripcion,eliminado,nro_orden) VALUES
       (91101,91001,'DEMO FINAL - OBJETOS','Encapsulamiento y polimorfismo.',FALSE,1),
       (91102,91001,'DEMO FINAL - COLECCIONES','Listas, conjuntos y mapas.',FALSE,2),
       (91103,91002,'DEMO FINAL - COMUNICACION','Intercambio de información.',FALSE,1),
       (91104,91002,'DEMO FINAL - COORDINACION','Colaboración y acuerdos.',FALSE,2),
       (91105,91003,'DEMO FINAL - SQL','Consultas y agregaciones.',FALSE,1),
       (91106,91003,'DEMO FINAL - INTEGRIDAD','Claves y transacciones.',FALSE,2),
       (91107,91004,'DEMO FINAL - DIAGNOSTICO','Investigación de problemas.',FALSE,1),
       (91108,91004,'DEMO FINAL - PRIORIDADES','Impacto y urgencia.',FALSE,2);
    INSERT INTO caracteristica_puesto(codigo_puesto,id_competencia,ponderacion_competencia) VALUES
       (9101,91001,6),(9101,91002,6),(9102,91003,6),(9102,91004,6),(9103,91002,6),(9103,91004,6);
    INSERT INTO tipo_respuesta(nombre,descripcion) VALUES
       ('DEMO FINAL - VERDADERO FALSO','Dos alternativas para preguntas conceptuales.') RETURNING id_tipo_respuesta INTO tipo_id;
    INSERT INTO item_respuesta(id_tipo_respuesta,orden,descripcion) VALUES
       (tipo_id,1,'VERDADERO'),(tipo_id,2,'FALSO');
    INSERT INTO tipo_respuesta(nombre,descripcion) VALUES
       ('DEMO FINAL - FRECUENCIA','Tres alternativas para situaciones de trabajo.') RETURNING id_tipo_respuesta INTO tipo_frecuencia;
    INSERT INTO item_respuesta(id_tipo_respuesta,orden,descripcion) VALUES
       (tipo_frecuencia,1,'NUNCA'),(tipo_frecuencia,2,'A VECES'),(tipo_frecuencia,3,'SIEMPRE');

    -- Cuatro preguntas por factor. Las ponderaciones suman exactamente 10.
    -- En los factores actitudinales: 0/2/8 o 8/2/0, según la conducta.
    FOR r IN SELECT * FROM (VALUES
      (91101,1,'Una clase puede encapsular datos mediante atributos privados.',1,FALSE),
      (91101,2,'Una interfaz obliga a conocer la implementación concreta para invocar sus operaciones.',2,FALSE),
      (91101,3,'El polimorfismo permite distintas implementaciones de una misma operación.',1,FALSE),
      (91101,4,'Un método final puede redefinirse libremente en una subclase.',2,FALSE),
      (91102,1,'Un conjunto evita elementos duplicados según su criterio de igualdad.',1,FALSE),
      (91102,2,'Una lista siempre impide almacenar elementos repetidos.',2,FALSE),
      (91102,3,'Un mapa asocia claves con valores.',1,FALSE),
      (91102,4,'Una lista y un mapa tienen exactamente la misma interfaz.',2,FALSE),
      (91103,1,'Confirmo que entendí los requisitos antes de empezar una tarea.',3,TRUE),
      (91103,2,'Oculto los problemas que pueden afectar al equipo.',1,TRUE),
      (91103,3,'Explico mis decisiones con información verificable.',3,TRUE),
      (91103,4,'Interrumpo a mis compañeros cuando están explicando una propuesta.',1,TRUE),
      (91104,1,'Acuerdo responsabilidades con mis compañeros antes de repartir tareas.',3,TRUE),
      (91104,2,'Cambio el trabajo compartido sin avisar a los demás.',1,TRUE),
      (91104,3,'Comparto información que ayuda a completar objetivos comunes.',3,TRUE),
      (91104,4,'Ignoro las dependencias entre mis tareas y las del equipo.',1,TRUE),
      (91105,1,'GROUP BY permite agrupar filas para calcular agregados.',1,FALSE),
      (91105,2,'WHERE se utiliza para modificar directamente los datos de una tabla.',2,FALSE),
      (91105,3,'JOIN permite combinar filas de tablas relacionadas.',1,FALSE),
      (91105,4,'COUNT(*) siempre devuelve exactamente una fila por cada registro sin agrupar.',2,FALSE),
      (91106,1,'Una clave primaria identifica un registro de forma única.',1,FALSE),
      (91106,2,'Una clave foránea permite referenciar cualquier valor aunque no exista en la tabla referida.',2,FALSE),
      (91106,3,'ROLLBACK puede deshacer modificaciones realizadas en una transacción no confirmada.',1,FALSE),
      (91106,4,'Una restricción UNIQUE permite duplicar libremente valores no nulos.',2,FALSE),
      (91107,1,'Reproduzco el problema antes de decidir cómo resolverlo.',3,TRUE),
      (91107,2,'Cambio varias cosas a la vez sin comprobar el origen del error.',1,TRUE),
      (91107,3,'Registro los pasos necesarios para reproducir un incidente.',3,TRUE),
      (91107,4,'Doy por resuelto un problema sin comprobar el resultado.',1,TRUE),
      (91108,1,'Considero el impacto de un incidente al asignarle prioridad.',3,TRUE),
      (91108,2,'Priorizo las tareas sin tener en cuenta los plazos acordados.',1,TRUE),
      (91108,3,'Comunico los bloqueos antes de que afecten la entrega.',3,TRUE),
      (91108,4,'Atiendo primero lo más sencillo aunque exista un incidente crítico.',1,TRUE)
    ) AS t(factor,numero,texto,correcta,frecuencia)
    LOOP
        INSERT INTO pregunta(id_factor,id_tipo_respuesta,nombre_pregunta,pregunta,descripcion,eliminada)
        VALUES(r.factor,CASE WHEN r.frecuencia THEN tipo_frecuencia ELSE tipo_id END,
            'DEMO-'||r.factor||'-'||r.numero,r.texto,'Pregunta ficticia para pruebas.',FALSE)
        RETURNING id_pregunta INTO pregunta_id;
        INSERT INTO pregunta_item_respuesta(id_pregunta,id_item_respuesta,ponderacion)
        SELECT pregunta_id,i.id_item_respuesta,CASE WHEN r.frecuencia AND i.orden=2 THEN 2
            WHEN i.orden=r.correcta THEN CASE WHEN r.frecuencia THEN 8 ELSE 10 END ELSE 0 END
        FROM item_respuesta i WHERE i.id_tipo_respuesta=CASE WHEN r.frecuencia THEN tipo_frecuencia ELSE tipo_id END;
    END LOOP;

    FOR r IN SELECT * FROM (VALUES
       (1,'ANA','ALVAREZ','M'),(2,'BRUNO','BENITEZ','H'),(3,'CARLA','CASTRO','M'),
       (4,'DIEGO','DIAZ','H'),(5,'ELENA','ESTEVEZ','M'),(6,'FRANCO','FERRER','H'),
       (7,'GABRIELA','GOMEZ','M'),(8,'HUGO','HERRERA','H'),(9,'INES','IGLESIAS','M'),
       (10,'JULIAN','JUAREZ','H')) AS t(numero,nombre,apellido,genero)
    LOOP
        INSERT INTO usuario_sistema(nombre,apellido,tipo_documento,documento)
        VALUES(r.nombre,'DEMO '||r.apellido,'DNI',(99000000+r.numero)::text) RETURNING id_usuario INTO usuario_id;
        INSERT INTO candidato(nro_candidato,id_usuario,fecha_de_nacimiento,genero,nacionalidad,email,escolaridad,eliminado,contacto)
        VALUES(910000+r.numero,usuario_id,DATE '1995-01-01'+r.numero*60,r.genero,'ARGENTINA',
            'demo'||r.numero||'@example.test','UNIVERSITARIO',FALSE,NULL);
    END LOOP;

    INSERT INTO evaluacion(codigo_puesto,nombre,descripcion,fecha_inicio)
    VALUES(9101,'DEMO FINAL - EVALUACION MIXTA','Evaluación ficticia con estados y resultados para el CU28.',ahora-interval '10 days')
    RETURNING id_evaluacion INTO evaluacion_id;
    SELECT array_agg(p.id_pregunta ORDER BY p.id_factor,p.nombre_pregunta) INTO preguntas_ids
    FROM pregunta p WHERE p.id_factor BETWEEN 91101 AND 91104 AND right(p.nombre_pregunta,1) IN ('1','2');
    IF cardinality(preguntas_ids) IS DISTINCT FROM 8 THEN RAISE EXCEPTION 'Se esperaban 8 preguntas para el cuestionario modelo.'; END IF;
    -- 1 y 2 libres; 3 aprobado, 4 no alcanza mínimos, 5 activo, 6 en proceso,
    -- 7 incompleto, 8 sin contestar, 9 activo vencido, 10 en proceso vencido.
    FOR n IN 3..10 LOOP
        estado := CASE n WHEN 3 THEN 'COMPLETO' WHEN 4 THEN 'COMPLETO' WHEN 5 THEN 'ACTIVO'
            WHEN 6 THEN 'EN_PROCESO' WHEN 7 THEN 'INCOMPLETO' WHEN 8 THEN 'SIN_CONTESTAR'
            WHEN 9 THEN 'ACTIVO' ELSE 'EN_PROCESO' END;
        activacion := CASE WHEN n IN (5,6) THEN ahora-interval '10 minutes' ELSE ahora-interval '9 days' END;
        inicio := CASE WHEN n IN (3,4,7,10) THEN activacion+interval '1 hour'
                       WHEN n=6 THEN ahora-interval '5 minutes' ELSE NULL END;
        fin := CASE WHEN n IN (3,4) THEN inicio+interval '30 minutes'
                    WHEN n=7 THEN inicio+interval '2 hours'
                    WHEN n=8 THEN activacion+interval '7 days' ELSE NULL END;
        ultimo_ingreso := CASE WHEN n IN (3,4,6,7,10) THEN inicio ELSE NULL END;
        accesos := CASE WHEN n IN (3,4,6,7,10) THEN 1 ELSE 0 END;
        INSERT INTO evaluacion_candidato(id_evaluacion,nro_candidato) VALUES(evaluacion_id,910000+n);
        INSERT INTO cuestionario(id_evaluacion,nro_candidato,estado_cuestionario,fecha_activacion,fecha_inicio,
          fecha_fin,fecha_ultimo_ingreso,cantidad_accesos,hash_clave_ingreso,tiempo_max_activo_segundos,
          tiempo_max_segundos,cantidad_accesos_max)
        VALUES(evaluacion_id,910000+n,estado,activacion,inicio,fin,ultimo_ingreso,accesos,hash_demo,604800,7200,5)
        RETURNING id_cuestionario INTO cuestionario_id;
        FOR posicion IN 1..4 LOOP
            completo := n IN (3,4) OR (n IN (6,7,10) AND posicion=1);
            INSERT INTO bloque_cuestionario(id_cuestionario,numero_de_bloque,cantidad_de_preguntas,completo)
            VALUES(cuestionario_id,posicion,2,completo) RETURNING id_bloque INTO bloque_id;
            FOR s IN SELECT * FROM unnest(preguntas_ids[(posicion*2-1):(posicion*2)]) WITH ORDINALITY AS t(id,orden)
            LOOP
                pregunta_actual := s.id;
                INSERT INTO pregunta_por_cuestionario(id_bloque,id_pregunta,orden_en_bloque,completa,
                     nombre_pregunta,pregunta_texto,id_factor_snapshot,id_competencia_snapshot)
                SELECT bloque_id,p.id_pregunta,s.orden::integer,completo,p.nombre_pregunta,p.pregunta,p.id_factor,f.id_competencia
                FROM pregunta p JOIN factor f USING(id_factor) WHERE p.id_pregunta=pregunta_actual
                RETURNING id_pregunta_cuestionario INTO pregunta_id;
                INSERT INTO opcion_por_cuestionario(id_pregunta_cuestionario,id_item_respuesta,descripcion,ponderacion)
                SELECT pregunta_id,i.id_item_respuesta,i.descripcion,pr.ponderacion
                FROM pregunta_item_respuesta pr JOIN item_respuesta i USING(id_item_respuesta)
                WHERE pr.id_pregunta=pregunta_actual;
                IF completo THEN
                    -- El candidato 4 falla colaboración; los demás responden correctamente los bloques completos.
                    UPDATE pregunta_por_cuestionario SET id_respuesta_seleccionada=(
                        SELECT o.id_item_respuesta FROM opcion_por_cuestionario o
                        WHERE o.id_pregunta_cuestionario=pregunta_id
                        ORDER BY CASE WHEN n=4 AND posicion>=3 THEN o.ponderacion ELSE -o.ponderacion END,o.id_item_respuesta LIMIT 1)
                    WHERE id_pregunta_cuestionario=pregunta_id;
                END IF;
            END LOOP;
        END LOOP;
        IF n IN (3,4) THEN
            INSERT INTO resultado_por_competencia(id_cuestionario,id_competencia,puntaje_obtenido)
            SELECT cuestionario_id,pq.id_competencia_snapshot,round(avg(o.ponderacion),2)
            FROM bloque_cuestionario b JOIN pregunta_por_cuestionario pq USING(id_bloque)
            JOIN opcion_por_cuestionario o ON o.id_pregunta_cuestionario=pq.id_pregunta_cuestionario
              AND o.id_item_respuesta=pq.id_respuesta_seleccionada
            WHERE b.id_cuestionario=cuestionario_id GROUP BY pq.id_competencia_snapshot;
        END IF;
    END LOOP;

    -- Identificadores de competencias/factores introducidos explícitamente: ajustar sus secuencias otra vez.
    FOR r IN SELECT * FROM (VALUES ('competencia','id_competencia'),('factor','id_factor')) AS t(tabla,columna) LOOP
        secuencia := pg_get_serial_sequence(format('public.%I',r.tabla),r.columna)::regclass;
        EXECUTE format('SELECT MAX(%I) FROM public.%I',r.columna,r.tabla) INTO maximo;
        EXECUTE format('SELECT last_value,is_called FROM %s',secuencia) INTO ultimo,utilizada;
        EXECUTE format('ALTER SEQUENCE %s RESTART WITH %s',secuencia,
            GREATEST(maximo+1,ultimo+CASE WHEN utilizada THEN 1 ELSE 0 END));
    END LOOP;

    -- Verificaciones internas: abortar toda la transacción si hay inconsistencias.
    IF (SELECT count(*) FROM pregunta WHERE id_factor BETWEEN 91101 AND 91108)<>32
       OR EXISTS (SELECT p.id_pregunta FROM pregunta p LEFT JOIN pregunta_item_respuesta pr USING(id_pregunta)
          WHERE p.id_factor BETWEEN 91101 AND 91108 GROUP BY p.id_pregunta,p.id_tipo_respuesta
          HAVING count(pr.id_item_respuesta)<>(SELECT count(*) FROM item_respuesta i WHERE i.id_tipo_respuesta=p.id_tipo_respuesta)
             OR sum(pr.ponderacion) IS DISTINCT FROM 10::numeric)
       OR (SELECT count(*) FROM cuestionario WHERE id_evaluacion=evaluacion_id)<>8
       OR (SELECT count(*) FROM bloque_cuestionario b JOIN cuestionario q USING(id_cuestionario)
           WHERE q.id_evaluacion=evaluacion_id)<>32
       OR (SELECT count(*) FROM pregunta_por_cuestionario pq JOIN bloque_cuestionario b USING(id_bloque)
           JOIN cuestionario q USING(id_cuestionario) WHERE q.id_evaluacion=evaluacion_id)<>64
       OR (SELECT count(*) FROM resultado_por_competencia rc JOIN cuestionario q USING(id_cuestionario)
           WHERE q.id_evaluacion=evaluacion_id)<>4 THEN
        RAISE EXCEPTION 'La carga de demostración no superó las comprobaciones de integridad.';
    END IF;
    RAISE NOTICE 'DEMO FINAL listo. Puestos 9101, 9102, 9103; candidatos 910001 a 910010.';
END
$demo$;
COMMIT;

-- Resumen (también al volver a ejecutar sin modificar datos).
SELECT c.nro_candidato,u.documento,u.apellido,u.nombre,q.estado_cuestionario,
       q.fecha_activacion,q.fecha_inicio,q.fecha_fin
FROM public.candidato c JOIN public.usuario_sistema u USING(id_usuario)
LEFT JOIN public.cuestionario q USING(nro_candidato)
WHERE c.nro_candidato BETWEEN 910001 AND 910010
ORDER BY c.nro_candidato,q.id_cuestionario;
