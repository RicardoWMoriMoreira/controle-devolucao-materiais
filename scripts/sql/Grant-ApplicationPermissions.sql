-- Executar com psql e ON_ERROR_STOP=1.
-- Parametro obrigatorio: runtime_role.
-- O papel deve existir e nao possuir privilegios administrativos.
-- Aplicar depois das migracoes, no banco destinado a aplicacao.

BEGIN;

GRANT CONNECT ON DATABASE :"DBNAME" TO :"runtime_role";
GRANT USAGE ON SCHEMA public TO :"runtime_role";

GRANT SELECT, INSERT, UPDATE, DELETE
ON TABLE
    public.app_users,
    public.materials,
    public.courses,
    public.course_materials,
    public.course_events,
    public.event_items
TO :"runtime_role";

COMMIT;
