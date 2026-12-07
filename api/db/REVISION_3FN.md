# Revisión del modelo relacional — CU13

Base analizada: TP-Desarrollo-Grupo8-CU01-CU06-CU09.zip. Fuentes: Det.pdf (DER conceptual entregado), DER_corregido.pdf (modelo lógico de la entrega anterior), enunciado de Diseño v2026.4.1, enunciado de Desarrollo 2026 y scripts/DAOs de la base indicada. No se inspeccionó una instancia de PostgreSQL de los integrantes del grupo; la revisión es del esquema y del código. Se conserva JDBC.

## Criterio

En 3FN, para cada dependencia funcional no trivial X -> A, X debe ser superclave o A debe formar parte de alguna clave candidata. Una clave primaria artificial por sí sola no prueba 3FN. Una fotografía histórica no equivale necesariamente al dato actual del catálogo. Una cantidad derivada de varias filas no constituye por sí sola una infracción formal de 3FN, pero puede generar inconsistencias si se almacena dos veces.

## Revisión tabla por tabla

| Tabla | Clave(s) / dependencia relevante | Decisión |
|---|---|---|
| empresa | id_empresa -> nombre, contacto, email | Datos propios de la empresa, sin repetirlos en puesto. DAO completa la lectura de contacto/email. |
| puesto | codigo -> id_empresa, nombre, descripcion, eliminada; nombre normalizado único | Se agrega eliminada, faltante respecto del DER. No se implementa CU11. Los puestos eliminados no se ofrecen para nuevas evaluaciones; se conservan para informes históricos. |
| competencia | id_competencia -> nombre, descripcion, eliminada | El código ingresado en CU13 ES el id_competencia (no se duplica). Índice único sobre nombre normalizado. No se inventa clasificación técnica/actitudinal: el CU13 solo solicita código/nombre/descripción. La clase base es concreta; se conservan ambas subclases. |
| caracteristica_puesto | (codigo_puesto,id_competencia) -> ponderacion_competencia | Relación N:M; ponderación depende del par completo. Se valida 0..10 y se corrigen los valores exactos de la demo antigua. |
| factor | id_factor -> id_competencia, nombre, descripcion, eliminado, nro_orden | No duplica el nombre de la competencia. CU17: nombre normalizado único y clave candidata (id_competencia, nro_orden). |
| tipo_respuesta | id_tipo_respuesta -> nombre, descripcion | Catálogo independiente. |
| item_respuesta | id_item_respuesta -> id_tipo_respuesta, orden, descripcion | No se repite el nombre del tipo. Revisar orden duplicado dentro de un tipo al desarrollar CU29. |
| pregunta | id_pregunta -> id_factor, id_tipo_respuesta, nombre_pregunta, pregunta, descripcion, eliminada | La competencia se obtiene por el factor, no se duplica en el catálogo. |
| pregunta_item_respuesta | (id_pregunta,id_item_respuesta) -> ponderacion | Peso por pregunta y alternativa; pertenencia al tipo y suma de 10 validadas por GestorPreguntas; se agregan consultas de auditoría. |
| usuario_sistema | id_usuario y (tipo_documento,documento) son claves candidatas | Nombre, apellido y documento viven aquí, no en candidato. |
| candidato | nro_candidato e id_usuario son claves candidatas | Perfil y baja lógica. Agrega contacto opcional del DER; el CSV del CU06 no lo incluye, por lo tanto no lo borra ni lo exige. Nacionalidad y escolaridad son valores atómicos; no hay evidencia de un catálogo dependiente adicional. |
| evaluacion | id_evaluacion -> codigo_puesto,nombre,descripcion,fecha_inicio | Ya separados por la migración CU25 anterior. Fecha de fin derivada de cuestionarios. No se fabrican descripciones/fechas para registros antiguos. |
| evaluacion_candidato | (id_evaluacion,nro_candidato) | Asociación N:M sin información repetida. |
| cuestionario | id_cuestionario y (id_evaluacion,nro_candidato) son claves candidatas | FK compuesta a evaluacion_candidato. Conserva estados, tiempos y accesos propios del cuestionario. |
| bloque_cuestionario | id_bloque y (id_cuestionario,numero_de_bloque) son claves candidatas | cantidad_de_preguntas es cantidad esperada del bloque generado; se audita contra las filas reales. Estado de cierre no se infiere solamente de cantidad de respuestas. |
| pregunta_por_cuestionario | id_pregunta_cuestionario, (id_bloque,orden_en_bloque), (id_bloque,id_pregunta) | Conserva texto y asociación histórica de la pregunta. Se elimina ponderacion_obtenida tras comprobar que coincide con la opción histórica. FK compuesta garantiza que la opción seleccionada pertenece a esta pregunta del cuestionario. |
| opcion_por_cuestionario | (id_pregunta_cuestionario,id_item_respuesta) -> descripcion,ponderacion | Copia histórica deliberada: el valor no depende exclusivamente del item actual. No se elimina. |
| resultado_por_competencia | id_resultado_competencia y (id_cuestionario,id_competencia) son claves candidatas | Resultado final de una competencia; se impone 0..10. El total por candidato se obtiene de estos resultados, no de otra tabla con el mismo total. |

## Diferencias respecto del DER conceptual y límites

- El DER Det.pdf incluye Resultado_por_candidato y subtipos de Competencia. Se mantiene el total calculado, sin tabla redundante; el CU13 no pide un tipo y no existe una regla para inferirlo. Actualizar el DER y diagrama de clases para reflejar estas decisiones antes de entregar. No se modificaron los PDFs.
- Los snapshots de factor/competencia se conservan como asociación histórica por pregunta de cuestionario, no como copia de su asociación actual. Los nombres de factor/competencia y el orden de opciones se siguen leyendo del catálogo; si los próximos CU permiten mover factores o reordenar opciones, revisar el versionado histórico antes de implementar esos cambios. No se certifica que toda la implementación tenga una historia completamente inmutable.
- Los resultados de competencia de cuestionarios anteriores pueden existir sin preguntas históricas (seeds de CU28). Se conservan. Los puntajes y descripciones no deducibles requieren revisión manual, no se inventan.
- El script de auditoría solo informa preguntas con opciones de otro tipo o sumas distintas a 10, bloques con cantidades inconsistentes, duplicados, ausencias históricas y pesos fuera de rango. Las reglas entre tablas son de integridad, no necesariamente infracciones de 3FN. Los CU22/CU29 deben mantener esas reglas en sus transacciones.
- El esquema y las dependencias conocidas son compatibles con 3FN para las relaciones de catálogo y asociaciones. No es una certificación de 3FN global de los datos reales: deben comprobarse las dependencias de negocio e históricos pendientes en la instancia del grupo.

## Migración de una base existente

Detener frontend y backend, realizar un backup de deso. Deben estar aplicados CU06, CU09 y cu25_evaluacion_datos.sql. Ejecutar `cu13_revision_bdd.sql` entero en el Query Tool de deso, una sola vez como migración (es repetible). No ejecutar seeds sobre una base existente. Si hay un error, ejecutar ROLLBACK y revisar el mensaje. No forzar el DROP de ponderacion_obtenida si la comparación histórica falla. La aplicación anterior al CU13 no debe ejecutarse contra la base migrada porque aún escribe en esa columna eliminada.

Ejecutar `auditoria_integridad.sql` para conocer los datos pendientes de revisión. Los resultados de las consultas de ausencias históricas no necesariamente son errores; analizar cada caso.

Para una instalación NUEVA, ejecutar en una base vacía los scripts en el siguiente orden de dependencias: cu20_schema, cu20_seed, cu21_schema, cu28_schema, cu28_seed, cu25_schema, cu25_seed, cu26_schema, cu26_seed, cu26_ajuste_demo_escala, cu06_schema, cu25_evaluacion_datos, cu09_schema, cu13_revision_bdd. Los nombres tienen extensión .sql. No repetirlos todos en una base ya instalada. La ejecución de este orden aún debe verificarse con PostgreSQL real.

## Patrón GoF: Template Method

PlantillaAlta<D,R>.ejecutarAlta fija el orden: validar todas las omisiones -> verificar duplicados -> registrar. GestorPuesto y GestorCompetencia implementan los pasos variables. El método público darDeAlta de cada gestor conserva @Transactional, y las escrituras permanecen en los DAO. El patrón evita repetir el algoritmo de alta y se puede reutilizar en CU17. No se cuenta DAO/DTO como uno de los cuatro patrones GoF adicionales exigidos.

## Verificación

Se analizaron las 18 tablas y los scripts del proyecto. Se comprobaron sintaxis Java y JSX, tipos de las clases modificadas mediante stubs de dependencias, 20 comprobaciones independientes de regresión y 14 nuevas comprobaciones de alta/búsqueda. Se agregaron pruebas JUnit/Mockito y de integración optativas. Maven, Spring Boot completo y PostgreSQL real no estuvieron disponibles en este entorno; se requieren pruebas locales antes del merge.

## CU22 y CU23

`cu23_auditoria.sql` crea la tabla de eventos de auditoría (usuario de sesión LDAP, fecha/hora, acción y referencia a la entidad). No requiere duplicar el usuario en los catálogos. El CU22 actualiza la pregunta y sus ponderaciones en una única transacción; el CU23 realiza la baja lógica y registra el evento en esa misma transacción. Ninguno modifica las fotografías de preguntas ni alternativas de cuestionarios existentes.

## CU24 y CU29

`tipo_respuesta` representa el catálogo de opciones reutilizable por varias preguntas. Su `descripcion` se recupera también al consultar por ID. `item_respuesta` representa cada alternativa y su orden dentro del tipo; no contiene ponderaciones, que dependen de la relación pregunta/alternativa. CU29 registra el tipo y las alternativas en una sola transacción mediante Template Method. La migración `cu29_schema.sql` agrega unicidad de nombre, de orden y descripción por tipo, y exige órdenes positivos. Comprueba los órdenes históricos consecutivos antes de confirmar; no borra ni renumera registros. Los nuevos registros se validan con órdenes 1..N, al menos dos alternativas (coherente con la auditoría existente), nombre y descripciones obligatorios. No se fuerza una descripción no nula para los tipos históricos. Ejecutar la migración sobre una base existente después de CU23; en instalaciones nuevas las restricciones también están en cu20_schema.sql. CU30 y CU31 quedan fuera de alcance.
