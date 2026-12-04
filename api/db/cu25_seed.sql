
INSERT INTO pregunta(id_factor, id_tipo_respuesta, nombre_pregunta, pregunta)
VALUES
 ((SELECT id_factor FROM factor WHERE nombre = 'Sintaxis'),
  (SELECT id_tipo_respuesta FROM tipo_respuesta WHERE nombre = 'SI_NO'),
  'J3', '¿Java admite bloques finally?'),
 ((SELECT id_factor FROM factor WHERE nombre = 'Colecciones'),
  (SELECT id_tipo_respuesta FROM tipo_respuesta WHERE nombre = 'SI_NO'),
  'J4', '¿Set permite valores duplicados?'),
 ((SELECT id_factor FROM factor WHERE nombre = 'Comunicación'),
  (SELECT id_tipo_respuesta FROM tipo_respuesta WHERE nombre = 'SI_NO'),
  'A2', '¿Compartís información que ayude a resolver problemas de equipo?')
ON CONFLICT DO NOTHING;

INSERT INTO pregunta_item_respuesta(id_pregunta, id_item_respuesta, ponderacion)
SELECT p.id_pregunta, i.id_item_respuesta,
       CASE WHEN i.descripcion = 'Sí' THEN 10 ELSE 0 END
FROM pregunta p JOIN item_respuesta i ON i.id_tipo_respuesta = p.id_tipo_respuesta
WHERE p.nombre_pregunta IN ('J1', 'J2', 'A1', 'J3', 'J4', 'A2')
ON CONFLICT (id_pregunta, id_item_respuesta) DO NOTHING;
