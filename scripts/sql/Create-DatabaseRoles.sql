-- Executar como administrador com psql e ON_ERROR_STOP=1.
-- Parametros obrigatorios: migration_role e runtime_role.
-- Usar nomes distintos para papeis novos.
-- Senhas e habilitacao de LOGIN sao etapas administrativas separadas.

BEGIN;

CREATE ROLE :"migration_role"
    NOLOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE
    NOREPLICATION NOBYPASSRLS;

CREATE ROLE :"runtime_role"
    NOLOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE
    NOREPLICATION NOBYPASSRLS;

COMMIT;
