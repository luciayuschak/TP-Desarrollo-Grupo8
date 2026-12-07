INSERT INTO competencia(nombre, descripcion) VALUES
    ('Programación Java', 'Conocimientos de Java'),
    ('Trabajo en equipo', 'Competencias de equipo');

INSERT INTO factor(id_competencia, nombre, nro_orden) VALUES
    ((SELECT id_competencia FROM competencia WHERE nombre='Programación Java'), 'Sintaxis', 1),
    ((SELECT id_competencia FROM competencia WHERE nombre='Programación Java'), 'Colecciones', 2),
    ((SELECT id_competencia FROM competencia WHERE nombre='Trabajo en equipo'), 'Comunicación', 1);

INSERT INTO tipo_respuesta(nombre, descripcion) VALUES
    ('SI_NO', 'Alternativas binarias');

INSERT INTO item_respuesta(id_tipo_respuesta, orden, descripcion) VALUES
    ((SELECT id_tipo_respuesta FROM tipo_respuesta WHERE nombre='SI_NO'), 1, 'Sí'),
    ((SELECT id_tipo_respuesta FROM tipo_respuesta WHERE nombre='SI_NO'), 2, 'No');

INSERT INTO pregunta(id_factor,id_tipo_respuesta,nombre_pregunta,pregunta) VALUES
    ((SELECT id_factor FROM factor WHERE nombre='Sintaxis'),
     (SELECT id_tipo_respuesta FROM tipo_respuesta WHERE nombre='SI_NO'),
     'J1','¿Java permite manejar excepciones checked?'),
    ((SELECT id_factor FROM factor WHERE nombre='Colecciones'),
     (SELECT id_tipo_respuesta FROM tipo_respuesta WHERE nombre='SI_NO'),
     'J2','¿HashMap almacena pares clave y valor?'),
    ((SELECT id_factor FROM factor WHERE nombre='Comunicación'),
     (SELECT id_tipo_respuesta FROM tipo_respuesta WHERE nombre='SI_NO'),
     'A1','¿Compartís los avances con tus compañeros?');
