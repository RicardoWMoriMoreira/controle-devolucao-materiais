-- Executar como administrador com psql e ON_ERROR_STOP=1.
-- Conectar ao banco novo, criado com template0.
-- Parametro obrigatorio: migration_role.
-- O papel de migracoes deve existir.

BEGIN;

DO $check$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM pg_class c
        JOIN pg_namespace n ON n.oid = c.relnamespace
        WHERE n.nspname = 'public'
          AND c.relkind IN ('r', 'p', 'v', 'm', 'S', 'f')
    ) THEN
        RAISE EXCEPTION 'O schema public deve estar vazio.';
    END IF;
END
$check$;

ALTER DATABASE :"DBNAME" OWNER TO :"migration_role";
REVOKE ALL ON DATABASE :"DBNAME" FROM PUBLIC;
GRANT CONNECT ON DATABASE :"DBNAME" TO :"migration_role";

ALTER SCHEMA public OWNER TO :"migration_role";
REVOKE ALL ON SCHEMA public FROM PUBLIC;

COMMIT;
