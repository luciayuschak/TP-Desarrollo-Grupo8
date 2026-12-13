\set ON_ERROR_STOP on
-- Instalación nueva, exclusivamente en el volumen administrado por Docker.
-- Orden explícito: las migraciones dependen de tablas y datos anteriores.
\i /scripts/cu20_schema.sql
\i /scripts/cu28_schema.sql
\i /scripts/cu20_seed.sql
\i /scripts/cu28_seed.sql
\i /scripts/cu21_schema.sql
\i /scripts/cu25_schema.sql
\i /scripts/cu25_seed.sql
\i /scripts/cu26_schema.sql
\i /scripts/cu06_schema.sql
\i /scripts/cu09_schema.sql
\i /scripts/cu25_evaluacion_datos.sql
\i /scripts/cu26_seed.sql
\i /scripts/cu13_revision_bdd.sql
\i /scripts/cu17_schema.sql
\i /scripts/cu23_auditoria.sql
\i /scripts/cu29_schema.sql
-- Marcar la inicialización completa sin introducir tablas de infraestructura.
-- La comprobación de salud consulta este comentario además del servidor TCP.
COMMENT ON SCHEMA public IS 'DESO Grupo 8: inicializacion Docker v1 completa';
