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

Na primeira verificação, a cópia restaurada já estava na versão 6.
A execução posterior em banco vazio confirmou a aplicação das seis
migrações com um papel sem privilégios administrativos.

A validação não cobre todas as operações da aplicação nem define
o processo definitivo de implantação.

Antes da implantação, ainda é necessário:

- Preparar um procedimento reproduzível de criação dos papéis e grants.
- Automatizar a execução das migrações em banco vazio, já validada manualmente.
- Executar migrações separadamente da aplicação.
- Garantir grants adequados para tabelas criadas por migrações futuras.
- Configurar credenciais e exposição de rede no ambiente hospedado.

A execução normal proposta usa somente a credencial da aplicação,
com Flyway desabilitado, após a conclusão das migrações.

Esta validação não representa execução da CI ou homologação em produção.

## Migrações aplicadas em banco vazio

- Data da execução: 13/10/2026.
- Banco: materials_migration_20261013_151650_822ed027.
- Papel: materials_migrator_ad1ce2ab.
- PostgreSQL 18.6 no Docker, backend com perfil prod.

O banco foi criado com template0. A consulta inicial confirmou
zero tabelas no schema public.

O papel recebeu a propriedade do banco e do schema public,
sem privilégios de superusuário, criação de bancos, criação de papéis,
replicação ou bypass de RLS. Sua autenticação por TCP foi confirmada.

Um backend temporário executou o Flyway com esse papel.
As migrações V1 a V6 foram aplicadas com sucesso, partindo do schema vazio.

O histórico confirmou seis registros com success=true e
installed_by=materials_migrator_ad1ce2ab. As sete tabelas, incluindo
flyway_schema_history, pertenciam ao mesmo papel.

O Hibernate validou a estrutura e o backend concluiu a inicialização.
As contagens de materiais, cursos, eventos e usuários permaneceram zero.

Ao terminar, o container temporário foi encerrado e removido,
e o papel foi alterado para NOLOGIN. O banco foi preservado.
A aplicação principal respondeu HTTP 200 em /api/auth/csrf.

Essa execução utilizou a conta de migrações também no datasource
do backend temporário. Ela comprova a aplicação das migrações com
permissões limitadas, mas não implementa um processo independente
de migração nem substitui a execução normal com a conta da aplicação.

O Compose principal permaneceu inalterado.
