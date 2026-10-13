# API — Controle de Devolução de Materiais

Base local: http://localhost:8080

## Convenções

- Cadastros e alterações com corpo usam application/json, exceto o login.
- Listagens retornam um array JSON; sem resultados, retornam [].
- Identificadores de cursos são UUIDs.
- Números de eventos e códigos de materiais são strings.
- Quantidades são inteiros.
- Respostas 204 não possuem corpo; não chamar response.json() nelas.
- Codificar segmentos de URL com encodeURIComponent no frontend.
- Não depender da ordem dos materiais para identificar um item: usar materialCode.

## Autenticação e CSRF

A API autentica por sessão. O navegador administra o cookie JSESSIONID.
Não existe token Bearer neste contrato.

| Método | Rota | Entrada | Sucesso |
| --- | --- | --- | --- |
| GET | /auth/csrf | Sem corpo | 200: headerName, parameterName e token |
| POST | /auth/login | Formulário: username e password | 204 |
| GET | /auth/me | Sem corpo | 200: username |
| POST | /auth/logout | Sem corpo | 204 |

Fluxo do frontend:

1. Consultar GET /auth/csrf, preservando o cookie.
2. Enviar o login com o token no cabeçalho indicado por headerName.
3. Após o login, consultar novamente /auth/csrf na mesma sessão.
4. Usar esse token nos pedidos POST, PUT e PATCH.
5. Consultar /auth/me para identificar o usuário autenticado.
6. Enviar POST /auth/logout com o token atual.
7. Antes de um novo login, obter outro token CSRF.

Exemplo da resposta de /auth/csrf:

```json
{
  "headerName": "X-CSRF-TOKEN",
  "parameterName": "_csrf",
  "token": "<valor retornado pela API>"
}
```

Exemplo da resposta de /auth/me:

```json
{"username": "ricardo"}
```

Login usa Content-Type: application/x-www-form-urlencoded.
Credenciais inválidas retornam 401.
Token CSRF ausente ou inválido pode retornar 403, inclusive no login.
As rotas de negócio exigem autenticação.

## Materiais

| Método | Rota | Entrada | Sucesso |
| --- | --- | --- | --- |
| POST | /materials | code, description, type | 201: Material |
| GET | /materials | active opcional | 200: Material[] |
| POST | /materials/{code}/deactivate | Sem corpo | 204 |
| POST | /materials/{code}/reactivate | Sem corpo | 204 |

Tipos: APOSTILA e KIT_ESTOJO.

Cadastro:

```json
{
  "code": "PR.0354",
  "description": "Apostila de combate a incendio",
  "type": "APOSTILA"
}
```

Resposta Material:

```json
{
  "code": "PR.0354",
  "description": "Apostila de combate a incendio",
  "type": "APOSTILA",
  "active": true
}
```

Regras:
- Código e descrição obrigatórios e não vazios.
- Código com no máximo 100 caracteres.
- Código único; duplicidade retorna 409.
- Novos materiais são ativos.
- Inativação preserva o histórico; repetição retorna 409.
- Material inexistente na inativação ou reativação retorna 404.
- Reativação preserva código, descrição e tipo.
- Reativar material já ativo retorna 409.
- Mudança concorrente detectada na inativação ou reativação retorna 409.

Filtros:
- /materials: todos.
- /materials?active=true: ativos.
- /materials?active=false: inativos.

## Cursos

| Método | Rota | Entrada | Sucesso |
| --- | --- | --- | --- |
| POST | /courses | name, materialCodes | 201: Course |
| GET | /courses | active opcional | 200: Course[] |
| PUT | /courses/{id}/composition | materialCodes, expectedMaterialCodes | 200: Course |
| POST | /courses/{id}/deactivate | Sem corpo | 204 |
| POST | /courses/{id}/reactivate | Sem corpo | 204 |

Cadastro:

```json
{
  "name": "Brigada de incendio",
  "materialCodes": ["PR.0354"]
}
```

Resposta Course:

```json
{
  "id": "a8fce5e3-8df5-4ee0-915d-22aca4c6c613",
  "name": "Brigada de incendio",
  "materialCodes": ["PR.0354"],
  "active": true
}
```

Substituição da composição:

```json
{
  "materialCodes": ["PR.0354", "SN.0201", "MA.0037"],
  "expectedMaterialCodes": ["PR.0354"]
}
```

Regras:
- Nome obrigatório e não vazio.
- materialCodes obrigatório; pode ser uma lista vazia.
- Códigos não vazios, com no máximo 100 caracteres e sem repetição.
- Materiais da composição precisam existir e estar ativos.
- PUT substitui a composição completa.
- Alterar a composição não modifica os itens de eventos anteriores.
- Inativação preserva o histórico; repetição retorna 409.
- Curso inexistente na alteração, inativação ou reativação retorna 404.
- Reativação preserva identificador, nome e composição.
- Reativar curso já ativo retorna 409.
- Mudança concorrente detectada na inativação ou reativação retorna 409.
- Reativar um curso não reativa seus materiais.
- O cadastro de eventos continua exigindo materiais ativos na composição.
- Conflito detectado na alteração da composição retorna 409.
- No PUT, expectedMaterialCodes é obrigatório e representa a composição
  existente quando o formulário foi aberto; pode ser uma lista vazia.
- Os códigos originais seguem as regras de preenchimento, tamanho e
  ausência de repetição. A comparação ignora a ordem dos materiais.
- Se a composição original informada diferir da composição atual,
  a alteração é recusada com 409, preservando os dados atuais.
- A ausência de expectedMaterialCodes retorna 400.
- Clientes da API precisam enviar os dois campos no PUT.
- A gravação também verifica mudanças detectadas durante a requisição.
- Essa proteção compara códigos; não utiliza um contador de versão.
  Uma composição alterada e depois restaurada aos mesmos códigos
  não é identificada como diferente.

Filtros:
- /courses: todos.
- /courses?active=true: ativos.
- /courses?active=false: inativos.

## Eventos

| Método | Rota | Entrada | Sucesso |
| --- | --- | --- | --- |
| POST | /events | number, courseId, items | 201: Event |
| GET | /events | status opcional | 200: Event[] |
| GET | /events/{number} | Sem corpo | 200: Event; 404 se ausente |
| POST | /events/{number}/return | Sem corpo | 200: Event |
| POST | /events/{number}/return/reopen | Sem corpo | 200: Event |
| PATCH | /events/{number}/items/{materialCode}/quantities | receivedQuantity, distributedQuantity, expectedReceivedQuantity, expectedDistributedQuantity | 200: Event |

Cadastro de um evento para um curso composto apenas por PR.0354:

```json
{
  "number": "267776",
  "courseId": "a8fce5e3-8df5-4ee0-915d-22aca4c6c613",
  "items": [
    {
      "materialCode": "PR.0354",
      "receivedQuantity": 20,
      "distributedQuantity": 11
    }
  ]
}
```

Resposta Event:

```json
{
  "number": "267776",
  "courseId": "a8fce5e3-8df5-4ee0-915d-22aca4c6c613",
  "returnStatus": "NAO_ENTREGUE",
  "items": [
    {
      "materialCode": "PR.0354",
      "receivedQuantity": 20,
      "distributedQuantity": 11,
      "returnQuantity": 9
    }
  ]
}
```

Correção de quantidades:

```json
{
  "receivedQuantity": 20,
  "distributedQuantity": 15,
  "expectedReceivedQuantity": 20,
  "expectedDistributedQuantity": 11
}
```

Regras:
- Número obrigatório, informado pelo usuário e único; duplicidade retorna 409.
- Curso precisa existir e estar ativo.
- A composição precisa estar disponível para o cadastro.
- Informar todos e somente os materiais previstos para o curso, sem repetição.
- A lista de itens deve conter pelo menos um material.
- Quantidades obrigatórias, inteiras e não negativas, até 2147483647.
- Valores JSON fracionários para quantidades retornam 400;
  não são truncados para inteiros.
- Quantidades acima do limite de Integer retornam 400.
- As mesmas regras de conversão valem para as quantidades originais
  enviadas na correção.
- distributedQuantity não pode superar receivedQuantity.
- returnQuantity é calculado pela API; não é informado pelo cliente.
- A devolução é confirmada para todos os materiais do evento juntos.
- Confirmação exige NAO_ENTREGUE; reabertura exige ENTREGUE.
- Transições incompatíveis com o estado atual retornam 409.
- Para corrigir um evento ENTREGUE, primeiro reabrir a devolução.
- Uma correção recalcula as quantidades a devolver e o status.
- O PATCH exige expectedReceivedQuantity e expectedDistributedQuantity:
  são as quantidades do material quando o formulário foi aberto.
- Os valores originais são obrigatórios, inteiros e não negativos;
  expectedDistributedQuantity não pode superar expectedReceivedQuantity.
- Se as quantidades atuais do material diferirem dos valores originais
  enviados, a correção é recusada com 409, sem sobrescrever os dados atuais.
- Após conflito, consulte novamente o evento antes de enviar outra correção.
- Clientes que não enviam os campos originais recebem 400.
  Backend e frontend devem ser atualizados juntos.
- A comparação usa os valores do material, sem um contador de versão.
  Não detecta uma mudança seguida de restauração aos mesmos valores,
  nem uma mudança anterior somente em outro material do evento.
- Conflito detectado por alteração concorrente retorna 409.

Status disponíveis:

| Valor | Significado |
| --- | --- |
| NAO_ENTREGUE | Há materiais a devolver, com devolução pendente |
| ENTREGUE | Devolução confirmada |
| SEM_MATERIAIS_A_DEVOLVER | Todos os itens têm quantidade a devolver igual a zero |

Sem status, GET /events retorna todos os eventos.
Exemplo de filtro: /events?status=NAO_ENTREGUE.

## Relatório PDF

GET /reports/events
GET /reports/events?status=NAO_ENTREGUE

Resposta:
- HTTP 200.
- Content-Type: application/pdf.
- Content-Disposition: attachment; filename="devolucao-materiais.pdf".
- Corpo binário: ler com response.blob(), não com response.json().
- Aceita os mesmos valores de status da listagem de eventos.
- Consulta vazia gera um PDF com mensagem de ausência de eventos.
- O relatório preserva a consulta de eventos históricos.
- Formato A4 em orientação paisagem.
- Tabela com evento, curso, descrição do material, recebido,
  entregue aos alunos, a devolver e status.
- Status: Não entregue em vermelho, Entregue em verde e
  Sem materiais a devolver em azul.
- Paginação conforme a altura das linhas e o espaço disponível.
- Eventos grandes podem continuar em outras páginas, repetindo sua identificação.
- Cabeçalho da tabela e numeração de páginas aparecem nas páginas do relatório.
- A tabela da interface e o PDF combinam a pesquisa por número e o status selecionado.
- O parâmetro opcional numberSearch procura um trecho do número do evento,
  ignorando diferenças entre maiúsculas e minúsculas e espaços nas extremidades.
- Sem pesquisa, ou com pesquisa vazia, o relatório considera apenas o status.
- Sem correspondências para os filtros, o PDF informa a ausência de eventos.

Exemplo de pesquisa combinada:
GET /reports/events?status=NAO_ENTREGUE&numberSearch=300001

## Erros e tratamento no frontend

| HTTP | Tratamento |
| --- | --- |
| 400 | Mostrar erro de dados ou parâmetros e permitir correção |
| 401 | Solicitar autenticação; a sessão pode ter expirado |
| 403 | Conferir CSRF e autorização; não repetir alterações automaticamente |
| 404 | Informar que o recurso não foi encontrado |
| 409 | Mostrar o conflito e atualizar os dados antes de nova tentativa |
| 500 | Informar falha inesperada |

Os handlers de negócio utilizam ProblemDetail.
Exemplo de erro de cadastro de curso:

```json
{
  "detail": "Material inativo: TEST-EXEMPLO",
  "instance": "/courses",
  "status": 400,
  "title": "Dados do curso invalidos"
}
```

Erros de validação podem incluir errors com field e message.
Não presumir que toda resposta de erro possui JSON: erros de segurança
podem vir sem corpo, e GET de evento ausente também pode retornar 404 sem corpo.
Não usar o texto da mensagem como identificador de uma regra.

## Integração com o navegador

Usar credentials: "include" nas chamadas fetch para preservar a sessão.

No desenvolvimento, o frontend usa http://localhost:5173 e chama /api.
O proxy do Vite encaminha as chamadas para http://localhost:8080,
removendo o prefixo /api.

Exemplo: /api/courses no frontend corresponde a /courses no backend.

Esse proxy é uma configuração de desenvolvimento. Na implantação,
é necessário configurar o encaminhamento de /api para o backend
ou definir outra estratégia de integração entre as origens.

Enviar o cabeçalho CSRF usando o nome retornado por /auth/csrf.
Não tentar ler JSESSIONID pelo JavaScript: o cookie é HttpOnly.
Não armazenar a senha do usuário após o login.

## Escopo atual

Não há endpoint público de cadastro de usuários.
O usuário inicial é criado pelo bootstrap habilitado explicitamente.
As listagens atuais não possuem paginação.
Esta documentação descreve o contrato atual; não adiciona novas rotas.
