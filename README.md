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

### Proteção de alterações não salvas

A proteção abrange o cadastro de eventos, a correção de quantidades,
o cadastro de materiais, o cadastro de cursos e a edição da composição.

- Ao trocar de seção ou sair com alterações não salvas, o sistema pede
  confirmação. Cancelar mantém o formulário e seus valores; confirmar
  descarta o preenchimento e continua a ação.
- Clicar na seção que já está aberta mantém o formulário.
- Na correção de quantidades e na edição da composição, o botão Cancelar
  também pede confirmação quando existem alterações.
- Restaurar os valores originais de uma edição remove o aviso de alterações.
- Salvar com sucesso limpa a indicação de alterações não salvas.
  Uma falha na operação mantém o preenchimento para revisão.
- Durante uma operação em andamento, a navegação entre seções e a saída
  ficam bloqueadas.
- Ao atualizar a página ou fechar a aba com alterações não salvas ou uma
  operação em andamento, o sistema solicita o aviso padrão do navegador.
  A exibição desse aviso depende do navegador.
- Baixar o PDF preserva o rascunho do cadastro de eventos.
- Enquanto houver um cadastro de evento preenchido, ficam bloqueadas
  as ações internas que poderiam desmontar esse formulário.
- Enquanto houver um cadastro de curso preenchido, a atualização da lista
  e a inativação ou reativação de cursos ficam bloqueadas.
  Abrir uma composição pede confirmação para descartar o cadastro.

Os rascunhos ficam apenas na memória da página; não há salvamento automático.
Confirmar o descarte, recarregar a página ou fechar a aba perde os dados
ainda não enviados. Os avisos não garantem a conclusão ou o cancelamento
de uma operação que já foi enviada à API.
F5 retorna a Eventos e reinicia os filtros.

## Validação

No backend, com DB_PASSWORD configurada e banco de testes disponível:

    .\mvnw.cmd verify

No frontend, execute na pasta frontend:

    npm.cmd run check

Esse comando executa testes, build e lint, nessa ordem.
Se uma etapa falhar, as seguintes não são executadas.

Para executar uma verificação individual:

    npm.cmd test
    npm.cmd run build
    npm.cmd run lint

Os testes de componentes usam Vitest, Testing Library e jsdom.
As chamadas à API são simuladas nesses testes; não é necessário iniciar
o backend nem disponibilizar o banco de dados.

Os testes verificam a proteção de alterações não salvas na correção
de quantidades e na edição da composição de cursos: recusar ou
confirmar o descarte, restaurar os valores originais e preservar
o preenchimento após uma falha ao salvar.

Na composição, também verificam que trocar materiais mantendo
a mesma quantidade é uma alteração e que restaurar os materiais
originais em outra ordem remove o aviso.

Os testes de integração da navegação usam o App e o formulário real
de materiais, com os serviços da API simulados. Verificam que recusar
o descarte mantém a seção e o preenchimento, confirmar permite trocar
de seção e descarta o rascunho, e navegar sem alterações ou clicar
na seção já aberta não solicita confirmação.

Também verificam que a navegação e a saída ficam bloqueadas durante
o cadastro de um material. Após sucesso, os controles são liberados
e o formulário é limpo; após falha, os controles são liberados,
o preenchimento é preservado e a confirmação de descarte continua ativa.

Os testes do cadastro de eventos verificam os materiais do curso
selecionado, a limpeza das quantidades ao trocar de curso, o bloqueio
de quantidades inválidas, a preservação dos dados após falha e
a limpeza do formulário após sucesso. Também conferem os dados
enviados ao serviço de cadastro.

Os testes de sessão verificam a exibição do login quando não há
usuário autenticado, a mensagem após falha de conexão e a recuperação
ao tentar novamente. No serviço de autenticação, verificam respostas
válidas, HTTP 401, erro HTTP, falha de rede e cancelamento da consulta
após dez segundos. O limite de tempo usa relógio simulado nos testes.

Os testes do relatório PDF verificam o envio combinado de status e
pesquisa por número, a criação do download e a liberação da URL temporária.
Também verificam respostas HTTP de erro e formatos diferentes de PDF.

Na integração com o App, verificam o bloqueio dos controles durante
o download, a preservação do rascunho após sucesso ou falha e o retorno
ao login quando a sessão expira.

Para executar os testes continuamente durante o desenvolvimento:

    npm.cmd run test:watch

Encerre esse modo com Ctrl+C. O Vitest está configurado para executar
com uma thread, opção validada no ambiente local.

O backend gera o JAR em target.
O frontend gera os arquivos de produção em dist.

## Configuração para implantação

O backend possui um perfil prod, ativado com
SPRING_PROFILES_ACTIVE=prod no ambiente de hospedagem.

Nesse perfil, configure as variáveis:

| Variável | Finalidade |
| --- | --- |
| DB_URL | URL JDBC do PostgreSQL, no formato jdbc:postgresql://host:porta/banco |
| DB_USERNAME | Usuário do banco |
| DB_PASSWORD | Senha do banco |
| PORT | Porta HTTP interna da aplicação; padrão 8080 |

No perfil prod, o endereço, usuário e senha do banco não possuem
valores padrão. Configure os valores no ambiente de hospedagem,
sem gravar credenciais no repositório.

O cookie de sessão é marcado como Secure. O acesso pelo navegador
deve usar HTTPS. Essa propriedade não instala certificados nem
configura HTTPS: isso depende da infraestrutura de implantação.

A criação automática do usuário inicial fica desabilitada.
O provisionamento do primeiro usuário deve ser planejado antes
da implantação.

O perfil prod foi incluído no JAR. A validação da execução com esse
perfil e da autenticação por HTTPS ainda faz parte da preparação
da implantação.

## Integração contínua

Os workflows ficam em .github/workflows:

- frontend-ci.yml: configura Node.js 24, instala as dependências
  com npm ci e executa npm run check (testes, build e lint).
- backend-ci.yml: configura Java 25 e PostgreSQL 18 temporário,
  depois executa o Maven Wrapper com verify, incluindo os testes
  de integração e a geração do JAR.

O banco da CI usa materials_return_test, usuário materials_app
e porta 5433. A senha definida no workflow serve exclusivamente
para esse banco temporário; não é a senha do ambiente local.
As migrações do Flyway preparam as tabelas durante os testes.

Os workflows são acionados por pushes e pull requests para main.
Também podem ser iniciados manualmente na aba Actions do repositório,
selecionando o workflow e clicando em Run workflow.

Consulte o resultado e os logs de cada etapa na aba Actions.
Esses workflows validam o projeto; não realizam implantação.

A execução depende de o GitHub Actions estar habilitado e de a conta
estar liberada para utilizá-lo. Ter o workflow publicado não significa
que sua execução foi concluída com sucesso.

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
