BEGIN;

ALTER TABLE candidato
    ADD COLUMN IF NOT EXISTS eliminado BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS fecha_de_nacimiento DATE,
    ADD COLUMN IF NOT EXISTS genero CHAR(1) CHECK (genero IN ('H', 'M')),
    ADD COLUMN IF NOT EXISTS nacionalidad VARCHAR(150),
    ADD COLUMN IF NOT EXISTS email VARCHAR(150),
    ADD COLUMN IF NOT EXISTS escolaridad VARCHAR(150);

-- Los seeds anteriores insertan identificadores de usuario explícitos.
-- Sincronizar la secuencia sin retrocederla, para permitir nuevas altas.
LOCK TABLE usuario_sistema IN SHARE ROW EXCLUSIVE MODE;
DO $$
DECLARE
    secuencia regclass := pg_get_serial_sequence('usuario_sistema', 'id_usuario')::regclass;
    maximo bigint;
BEGIN
    SELECT MAX(id_usuario) INTO maximo FROM usuario_sistema;
    IF maximo IS NOT NULL AND maximo >= 1 THEN
        PERFORM setval(secuencia, GREATEST(maximo, COALESCE(pg_sequence_last_value(secuencia), 1)), true);
    END IF;
END $$;

COMMIT;
