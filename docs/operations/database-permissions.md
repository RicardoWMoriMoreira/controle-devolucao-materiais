# Validação local de permissões do PostgreSQL

## Objetivo

Validar a separação entre o papel responsável pelas migrações e o papel
utilizado pela aplicação, em uma cópia restaurada do banco Docker.

Execução realizada em 13/10/2026. A configuração principal do Docker
permaneceu inalterada.

## Ambiente

- PostgreSQL 18.6 no Docker.
- Backend com perfil prod.
- Banco separado: materials_restore_permissions_20261013_141622_ed9f94ed.
- Papel de migrações: materials_migration_check_87c70169.
- Papel da aplicação: materials_runtime_check_87c70169.
- Proxy HTTPS temporário em https://localhost:8444.

O backup foi restaurado pelos scripts Backup-Database.ps1 e
Restore-Database.ps1. A cópia continha três materiais e seis migrações
aplicadas, antes dos testes de gravação.

## Permissões configuradas

Os dois papéis foram criados sem privilégios de superusuário, criação
de bancos, criação de papéis, replicação ou bypass de RLS.

O papel de migrações recebeu a propriedade do banco restaurado,
do schema public e das sete tabelas existentes, incluindo
flyway_schema_history.

O papel da aplicação recebeu CONNECT no banco, USAGE no schema public
e SELECT, INSERT, UPDATE e DELETE nas seis tabelas da aplicação:

- app_users
- materials
- courses
- course_materials
- course_events
- event_items

Não recebeu propriedade das tabelas, CREATE no schema, TRUNCATE
ou acesso à tabela flyway_schema_history.

## Verificações executadas

### Permissões SQL

Com SET LOCAL ROLE, o papel da aplicação consultou, inseriu, alterou
e excluiu um material temporário.

Foram recusadas as tentativas de criar tabela, executar TRUNCATE
em materials e consultar flyway_schema_history.

O papel de migrações consultou o histórico do Flyway e criou, alterou
e removeu uma tabela temporária.

Essas verificações ocorreram em uma transação encerrada com ROLLBACK.

### Autenticação e inicialização

Após definir senhas e habilitar LOGIN temporariamente, os dois papéis
autenticaram por TCP. A aplicação consultou materiais e o papel
de migrações consultou as seis migrações existentes.

Um backend temporário iniciou com credenciais distintas para o
datasource e o Flyway. O Flyway validou as seis migrações existentes;
o schema já estava atualizado.

As conexões persistentes observadas em pg_stat_activity pertenciam
ao papel da aplicação.

### Interface e persistência

No ambiente HTTPS temporário foi cadastrado o material
ERMISSION-APP-001, do tipo APOSTILA, com a descrição
Material de validação das permissões.

A consulta SQL confirmou o registro no banco restaurado.

### Execução sem credenciais de migração

Um segundo backend temporário iniciou com o papel da aplicação,
SPRING_FLYWAY_ENABLED=false e bootstrap de usuário desabilitado.

Foi confirmada a ausência de SPRING_FLYWAY_PASSWORD no container.
O endpoint /auth/csrf respondeu HTTP 200.

O proxy HTTPS foi redirecionado para esse backend e também respondeu
HTTP 200. A verificação manual informada do PDF mostrou o evento
DOCKER-COMP-001, com 20 recebidos, 15 entregues aos alunos,
5 a devolver e situação Não entregue.

## Encerramento

Os três containers temporários já estavam ausentes na conferência
de encerramento.

Os dois papéis de validação foram alterados para NOLOGIN.
A consulta confirmou rolcanlogin=false e rolsuper=false.

O banco restaurado e o backup foram preservados.
A aplicação principal respondeu HTTP 200 em /api/auth/csrf.

## Limites e próximos passos

Esta evidência valida a proposta em um banco separado. O Compose
principal ainda utiliza materials_app com privilégios de superusuário.

Não foram executadas migrações novas com o papel de migrações:
a cópia restaurada já estava na versão 6.

A validação não cobre todas as operações da aplicação nem define
o processo definitivo de implantação.

Antes da implantação, ainda é necessário:

- Preparar um procedimento reproduzível de criação dos papéis e grants.
- Validar a aplicação das migrações em banco vazio.
- Executar migrações separadamente da aplicação.
- Garantir grants adequados para tabelas criadas por migrações futuras.
- Configurar credenciais e exposição de rede no ambiente hospedado.

A execução normal proposta usa somente a credencial da aplicação,
com Flyway desabilitado, após a conclusão das migrações.

Esta validação não representa execução da CI ou homologação em produção.
