INSERT INTO empresa(id_empresa, nombre, nro_contacto, email) VALUES
    (10, 'Empresa Demo', '0342-000000', 'demo@example.com');
INSERT INTO puesto(codigo, id_empresa, nombre) VALUES
    (100, 10, 'Desarrollador Java'),
    (200, 10, 'Diseñador UX');

INSERT INTO usuario_sistema(id_usuario,nombre,apellido,tipo_documento,documento) VALUES
    (1,'ANA','GARCIA','DNI','30111222'),
    (2,'BRUNO','LOPEZ','DNI','30222333'),
    (3,'CARLA','PEREZ','DNI','30333444'),
    (4,'DIEGO','SUAREZ','DNI','30444555'),
    (5,'ELENA','MARTINEZ','DNI','30555666'),
    (6,'FELIPE','ROJAS','DNI','30666777'),
    (7,'GABRIELA','NUÑEZ','DNI','30777888');
INSERT INTO candidato(nro_candidato,id_usuario) VALUES
    (1,1),(2,2),(3,3),(4,4),(5,5),(6,6),(7,7);

INSERT INTO evaluacion(id_evaluacion,codigo_puesto,nombre) VALUES
    (1001,100,'Convocatoria Octubre'),
    (1002,100,'Convocatoria Noviembre');
INSERT INTO evaluacion_candidato(id_evaluacion,nro_candidato) VALUES
    (1001,1),(1001,2),(1001,3),(1001,4),(1001,5),(1001,6),
    (1002,1),(1002,7);

INSERT INTO caracteristica_puesto(codigo_puesto,id_competencia,ponderacion_competencia) VALUES
    (100,(SELECT id_competencia FROM competencia WHERE nombre='Programación Java'),60),
    (100,(SELECT id_competencia FROM competencia WHERE nombre='Trabajo en equipo'),50);

INSERT INTO cuestionario(id_cuestionario,id_evaluacion,nro_candidato,estado_cuestionario,
                         fecha_inicio,fecha_fin,fecha_ultimo_ingreso,cantidad_accesos) VALUES
    (10001,1001,1,'COMPLETO','2026-10-20 10:00','2026-10-20 11:00','2026-10-20 11:00',2),
    (10002,1001,2,'COMPLETO','2026-10-21 09:00','2026-10-21 09:50','2026-10-21 09:50',1),
    (10003,1001,3,'EN_PROCESO','2026-10-22 08:00',NULL,'2026-10-22 08:25',2),
    (10004,1001,4,'INCOMPLETO','2026-10-22 08:00',NULL,'2026-10-22 09:00',3),
    (10005,1001,5,'SIN_CONTESTAR',NULL,NULL,NULL,0),
    (10006,1001,6,'ACTIVO',NULL,NULL,NULL,0),
    (10007,1002,7,'COMPLETO','2026-11-01 14:00','2026-11-01 14:45','2026-11-01 14:45',1),
    (10008,1002,1,'COMPLETO','2026-11-02 09:00','2026-11-02 09:40','2026-11-02 09:40',1);
INSERT INTO resultado_por_competencia(id_cuestionario,id_competencia,puntaje_obtenido) VALUES
    (10001,(SELECT id_competencia FROM competencia WHERE nombre='Programación Java'),80),
    (10001,(SELECT id_competencia FROM competencia WHERE nombre='Trabajo en equipo'),70),
    (10002,(SELECT id_competencia FROM competencia WHERE nombre='Programación Java'),70),
    (10002,(SELECT id_competencia FROM competencia WHERE nombre='Trabajo en equipo'),45),
    (10007,(SELECT id_competencia FROM competencia WHERE nombre='Programación Java'),90),
    (10007,(SELECT id_competencia FROM competencia WHERE nombre='Trabajo en equipo'),85),
    (10008,(SELECT id_competencia FROM competencia WHERE nombre='Programación Java'),75),
    (10008,(SELECT id_competencia FROM competencia WHERE nombre='Trabajo en equipo'),65);
