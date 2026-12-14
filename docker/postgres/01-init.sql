\set ON_ERROR_STOP on

\i /scripts/01_creacion_bdd.sql
\i /scripts/02_poblar_bdd.sql

COMMENT ON SCHEMA public IS 'DESO Grupo 8: inicializacion Docker v2 completa';
