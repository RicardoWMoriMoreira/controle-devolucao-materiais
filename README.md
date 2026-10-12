# Controle de Devolução de Materiais

Sistema para cadastrar materiais e cursos, registrar eventos,
acompanhar devoluções e gerar relatórios PDF.

## Pré-requisitos

- Java 25.
- Node.js e npm.
- PostgreSQL em execução na porta 5433.
- Usuário de banco: materials_app.
- Banco da aplicação: materials_return.
- Banco de testes: materials_return_test.

Os bancos e as permissões devem estar configurados previamente.
O Flyway cria e atualiza as tabelas.

## Executar o backend

Abra um PowerShell na pasta backend.

Configure DB_PASSWORD nesse terminal usando a senha de materials_app.
Para solicitar a senha sem exibi-la:

    $senhaBanco = Read-Host "Senha do banco para materials_app" -AsSecureString

Converta e configure a variável:

    $env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", $senhaBanco).Password
    Remove-Variable senhaBanco

Inicie a API:

    .\mvnw.cmd spring-boot:run

Aguarde Started MaterialsReturnApplication.
Endereço: http://localhost:8080.

Mantenha o terminal aberto. Ctrl+C encerra a aplicação.
DB_PASSWORD vale para esse terminal e seus processos.

Não é necessário abrir pgAdmin ou psql.
O serviço do PostgreSQL precisa estar em execução.

## Executar o frontend

Em outro PowerShell, na pasta frontend, instale as dependências
na primeira execução:

    npm.cmd ci

Inicie o servidor:

    npm.cmd run dev

Acesse http://localhost:5173.
Mantenha o terminal aberto. Ctrl+C encerra o Vite.

O proxy do Vite encaminha /api para http://localhost:8080,
removendo o prefixo /api. Essa configuração é de desenvolvimento.
A implantação exige configuração própria para encaminhar as chamadas.

## Autenticação

Use um usuário já cadastrado no sistema.
A senha do login é diferente da senha do banco materials_app.

A autenticação utiliza sessão e proteção CSRF.
Reiniciar a API pode exigir novo login.

Não registre senhas no Git ou na documentação.
Não existe cadastro público de usuários.
A criação do usuário inicial depende do bootstrap habilitado explicitamente.

## Funcionalidades

- Eventos: cadastro, pesquisa por número e filtro por status.
- Correção de quantidades, confirmação e reabertura de devolução.
- Materiais: cadastro, consulta, inativação e reativação.
- Cursos: cadastro, edição da composição, inativação e reativação.
- PDF em A4 paisagem com cores por status.

Alterar a composição do curso preserva os itens de eventos anteriores.
Inativar materiais ou cursos preserva o histórico.
Reativar um curso não reativa seus materiais.

A pesquisa por número e o filtro por status são combinados
na tabela da interface e no relatório PDF.

Trocar de seção limpa formulários ainda não enviados.
Salve ou cancele antes de navegar.
F5 retorna a Eventos e reinicia os filtros.

## Validação

No backend, com DB_PASSWORD configurada e banco de testes disponível:

    .\mvnw.cmd verify

No frontend:

    npm.cmd run build
    npm.cmd run lint

O backend gera o JAR em target.
O frontend gera os arquivos de produção em dist.

## Problemas comuns

- Falha de senha para materials_app: configure DB_PASSWORD
  no terminal do backend com a senha desse usuário de banco.
- Porta ocupada: confira se outra instância já está em execução.
- Falha na consulta de sessão: confira a API e clique em Tentar novamente.
- A consulta de sessão possui limite de espera de 10 segundos.

Para conferir a comunicação, consulte /auth/csrf na porta 8080
e /api/auth/csrf na porta 5173. Ambas devem retornar HTTP 200.

## Documentação

- [Contrato da API](docs/api/README.md)
- [Arquitetura inicial](docs/architecture/ADR-001-arquitetura-inicial.md)
- [Requisitos de cursos](docs/requirements/RF-002-RF-004-cursos.md)
- [Cadastro de materiais](docs/requirements/RF-003-cadastro-materiais.md)
