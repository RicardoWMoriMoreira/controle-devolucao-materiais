# Validação do fluxo completo no Docker HTTPS local

- Data da confirmação: 13/10/2026.
- Versão testada: commit e660bc4.
- Ambiente: Docker Compose, perfil prod e Nginx com HTTPS local.
- Endereço: https://localhost:8443.
- Execução: manual, por Ricardo Moreira.
- Resultado informado: etapas 1 a 7 aprovadas.

## Dados utilizados

- Material: DOCKER-PERSIST-001.
- Curso: Curso teste completo Docker.
- Evento: DOCKER-E2E-001.

## Resultados

| Etapa | Verificação | Resultado |
| --- | --- | --- |
| 1 | Cadastro do curso com o material selecionado | Aprovado |
| 2 | Evento com 20 recebidos, 15 entregues aos alunos, 5 a devolver e situação Não entregue | Aprovado |
| 3 | Correção para 22 recebidos, 16 entregues aos alunos e 6 a devolver | Aprovado |
| 4 | PDF filtrado por número e situação Não entregue, com identificação e quantidades corretas | Aprovado |
| 5 | Registro da devolução e mudança da situação para Entregue | Aprovado |
| 6 | PDF filtrado por número e situação Entregue, mantendo as quantidades 22, 16 e 6 | Aprovado |
| 7 | Consulta após F5 preservando os dados e a situação do evento | Aprovado |

## Alcance

O teste verificou o fluxo integrado pela interface e os relatórios PDF
no ambiente HTTPS local, usando imagens compiladas do código-fonte.

Não substitui testes automatizados, revisão de segurança nem validação
no ambiente de hospedagem. A execução da CI no GitHub permanece pendente
da liberação da conta.

Os registros de teste foram mantidos no banco Docker.

## Homologação adicional

- Data da confirmação: 13/10/2026.
- Referência do repositório durante a rodada: b3170f6.
- Ambiente: mesma aplicação Docker HTTPS local.
- Execução manual por Ricardo Moreira, com confirmação dos passos
  e capturas de tela durante os testes.

| Cenário | Resultado observado |
| --- | --- |
| Reabertura e nova confirmação | DOCKER-E2E-001 passou de Entregue para Não entregue e novamente para Entregue, preservando as quantidades 22, 16 e 6 |
| Saldos iguais a zero | DOCKER-ZERO-001 apresentou Sem materiais a devolver; passos da interface, PDF e consulta após F5 foram confirmados |
| PDF sem correspondências | Pesquisa sem resultados gerou PDF com mensagem de ausência de eventos; a consulta voltou ao normal após limpar a pesquisa |
| Alteração da composição | DOCKER-COMP-002 apresentou os dois materiais; eventos anteriores mantiveram a composição e as quantidades, conforme confirmação do executor |
| Material inativo | Cadastro recusado enquanto DOCKER-KIT-002 estava inativo; preenchimento preservado |
| Material reativado | DOCKER-INATIVO-001 foi cadastrado após reativar DOCKER-KIT-002 |
| Curso inativo | Curso indisponível para novo cadastro; histórico preservado conforme confirmação do executor |
| Curso reativado | Curso voltou à seleção com os dois materiais; persistência após F5 confirmada |
| Número de evento duplicado | Tentativa com DOCKER-INATIVO-001 recusada, preservando o preenchimento |
| Quantidade inválida | Navegador impediu entrega de 11 unidades quando o recebido era 10 |
| Quantidade corrigida | DOCKER-INVALIDO-001 cadastrado com kit 10/8/2 e material de persistência 20/15/5 |

As quantidades acima seguem a ordem recebido, entregue aos alunos
e a devolver.

DOCKER-COMP-001 foi criado antes da composição corrigida.
DOCKER-COMP-002 foi utilizado para validar o novo evento com dois materiais.

### Pendências identificadas

- A mensagem antiga de erro foi corrigida: editar o número, recebido
  ou entregue aos alunos remove o aviso, preservando os demais dados.
  A correção foi validada manualmente no Docker HTTPS em 13/10/2026
  e por três testes de regressão. Os 37 testes, build e lint passaram
  no Windows e durante o build Docker.
- A recusa de quantidade inválida foi observada na validação do navegador;
  esta rodada não comprova isoladamente a recusa pela API.
- Em 13/10/2026, foram confirmados manualmente: recusa do código de
  material duplicado DOCKER-PERSIST-001, preservação do material original,
  recusa de descrição vazia ou composta apenas por espaços e cadastro
  de DOCKER-VALIDACAO-001 com descrição válida e tipo APOSTILA.
  A consulta após F5 confirmou um único registro com esse código.
- Também foram confirmadas a recusa de nome de curso vazio ou composto
  apenas por espaços e a criação de Curso validação Docker com somente
  DOCKER-VALIDACAO-001. Nome, situação ativa e composição persistiram
  após F5.
- Outros casos de dados inválidos previstos no contrato ainda precisam
  de revisão das evidências; a aprovação dessa categoria permanece parcial.
- A correção concorrente de quantidades foi verificada por teste
  automatizado com duas transações independentes no PostgreSQL local,
  usando materials_return_test. Partindo do mesmo estado original,
  somente uma correção foi aceita; a outra foi recusada e os valores
  da vencedora permaneceram gravados. Os registros próprios do teste
  foram removidos ao terminar.
- EventCorrectionWebTest verificou sete cenários na camada web:
  sucesso, entrega acima do recebido, quantidade negativa, quantidade
  ausente, conflito HTTP 409, ausência de CSRF e ausência de autenticação.
  Controller, serviço de correção e domínio reais foram utilizados,
  com repositório simulado.
- Em 13/10/2026, a validação completa local executou 174 testes,
  sem falhas, erros ou testes ignorados, e gerou o JAR.
  Esse total inclui o teste demonstrativo SevenEventsReportTest,
  que permanece fora do versionamento.
- Essa evidência automatizada é separada da homologação manual Docker.
  Demais conflitos continuam pendentes. O teste de transações simultâneas
  cobre a gravação no banco; a proteção do formulário foi validada
  separadamente na rodada descrita abaixo.

Esta rodada amplia a homologação manual local; não representa aprovação
de segurança, execução bem-sucedida da CI ou homologação em produção.

## Correção com formulário desatualizado

- Data da confirmação: 13/10/2026.
- Ambiente manual: Docker HTTPS em https://localhost:8443.
- Execução manual por Ricardo Moreira; etapas 1 a 7 confirmadas.
- Evento: DOCKER-CONFLITO-001.
- Curso: Curso validação Docker.

Duas abas abriram a correção do mesmo material com 20 recebidos
e 10 entregues aos alunos. A primeira salvou a entrega de 12 unidades,
resultando em 8 a devolver.

A segunda tentou salvar 11 unidades entregues com as quantidades
originais da abertura. A operação foi recusada por conflito e o rascunho
foi preservado. Após atualizar a consulta, permaneceram os valores
20 recebidos, 12 entregues e 8 a devolver. Cancelar o rascunho e reabrir
a correção mostrou os dados atuais.

A API exige expectedReceivedQuantity e expectedDistributedQuantity.
Os testes do serviço e da camada web verificaram a recusa dos valores
originais desatualizados; a camada web também verificou a obrigatoriedade
dos novos campos. Os testes do formulário verificaram o envio e a
preservação desses valores após conflito e nova tentativa.

Validações concluídas:
- Backend local: 178 testes, sem falhas ou erros, e JAR gerado.
- Frontend local: 39 testes, build e lint aprovados.
- Build Docker: backend compilado e 39 testes, build e lint do frontend
  aprovados; imagens atualizadas juntas.

O total local do backend inclui SevenEventsReportTest, fora do versionamento.
A comparação protege o material editado por seus valores originais.
Não detecta mudanças revertidas aos mesmos valores nem mudanças anteriores
somente em outros materiais. Não equivale a versionamento completo do evento.

## Composição com formulário desatualizado

- Data da confirmação: 13/10/2026.
- Ambiente: Docker HTTPS local, em https://localhost:8443.
- Execução manual por Ricardo Moreira.
- Curso utilizado: Curso conflito composição Docker.

As duas abas abriram a composição contendo somente DOCKER-VALIDACAO-001.
Na primeira aba, DOCKER-KIT-002 foi acrescentado e a composição foi salva.

Na segunda aba, ainda com a composição original aberta, foi selecionado
DOCKER-PERSIST-001 e realizada uma tentativa de salvar. A aplicação recusou
a alteração com a mensagem de composição modificada, preservando a seleção
do formulário e os dados gravados pela primeira aba.

Após cancelar, atualizar a página e reabrir a composição, foram confirmados
DOCKER-KIT-002 e DOCKER-VALIDACAO-001 selecionados e DOCKER-PERSIST-001
desmarcado.

O contrato passou a exigir expectedMaterialCodes na substituição da
composição. A comparação ignora a ordem e recusa com HTTP 409 os códigos
originais que diferirem dos atuais. A ausência do campo retorna HTTP 400.

Validações automatizadas locais concluídas:

- Backend: 190 testes, sem falhas, erros ou testes ignorados.
- O total do backend inclui SevenEventsReportTest, demonstrativo que
  permanece fora do versionamento.
- CourseCompositionWebTest: sete cenários aprovados.
- Frontend: 41 testes aprovados, além de build e lint.
- Imagens Docker atualizadas e aplicação disponível em HTTPS.

A comparação utiliza os códigos originais, sem contador de versão.
Mudanças revertidas aos mesmos códigos não são identificadas.
Essa validação não comprova todos os conflitos possíveis nem substitui
a execução da CI ou a homologação no ambiente de produção.

## Alterações simultâneas de composição no PostgreSQL

- Data da execução: 13/10/2026.
- Teste: CourseCompositionConcurrencyTest.
- Ambiente: PostgreSQL local na porta 5433, banco materials_return_test.

Duas transações independentes tentaram substituir a composição do mesmo
curso, partindo do mesmo estado original. Cada proposta acrescentava
um material diferente ao material original.

Exatamente uma alteração foi aceita. A outra foi recusada pelo adaptador
de persistência. A consulta posterior confirmou a composição vencedora,
sem mistura com a proposta recusada, preservando nome, identificação
e situação ativa do curso.

O teste utilizou registros próprios e removeu o curso e os três materiais
ao terminar. A composição original em memória também permaneceu intacta.

O teste isolado foi aprovado. A validação completa local do backend
executou 191 testes, sem falhas, erros ou testes ignorados, e gerou o JAR.
Esse total inclui SevenEventsReportTest, demonstrativo fora do versionamento.

Essa evidência verifica a gravação concorrente no PostgreSQL e complementa
o teste manual de formulário desatualizado. Não comprova todos os conflitos
de devolução, inativação ou reativação, nem representa execução da CI.

## Confirmações simultâneas de devolução no PostgreSQL

- Data da execução: 13/10/2026.
- Teste: EventReturnConcurrencyTest.
- Ambiente: PostgreSQL local na porta 5433, banco materials_return_test.

Duas transações independentes tentaram confirmar a devolução do mesmo
evento, inicialmente na situação NAO_ENTREGUE.

Exatamente uma confirmação foi aceita pelo adaptador de persistência.
A outra foi recusada. A consulta posterior confirmou a situação ENTREGUE,
preservando a identificação do evento, o curso e o material, com
20 recebidos, 15 entregues aos alunos e 5 a devolver.

Uma nova tentativa de confirmação também foi recusada, mantendo
a situação ENTREGUE. Os registros próprios do teste foram removidos
ao terminar.

O teste isolado foi aprovado. A validação completa local do backend
executou 192 testes, sem falhas, erros ou testes ignorados, e gerou o JAR.
Esse total inclui SevenEventsReportTest, demonstrativo fora do versionamento.

Essa evidência verifica a confirmação concorrente no adaptador PostgreSQL.
Não verifica isoladamente a resposta HTTP nem cobre reaberturas simultâneas,
confirmação concorrente com correção ou todas as mudanças de situação.
Não representa execução da CI ou homologação em produção.

## Reaberturas simultâneas de devolução no PostgreSQL

- Data da execução: 13/10/2026.
- Teste: EventReturnConcurrencyTest.
- Ambiente: PostgreSQL local na porta 5433, banco materials_return_test.

Após confirmar a devolução de um evento próprio do teste, duas transações
independentes tentaram reabrir sua devolução.

Exatamente uma reabertura foi aceita pelo adaptador de persistência.
A outra foi recusada. A consulta posterior confirmou a situação NAO_ENTREGUE,
preservando a identificação do evento, o curso e o material, com
20 recebidos, 15 entregues aos alunos e 5 a devolver.

Uma nova tentativa de reabertura também foi recusada. Os registros
próprios do teste foram removidos ao terminar.

Os dois testes de EventReturnConcurrencyTest foram aprovados.
A validação completa local do backend executou 193 testes, sem falhas,
erros ou testes ignorados, e gerou o JAR. Esse total inclui
SevenEventsReportTest, demonstrativo fora do versionamento.

Essa evidência verifica reaberturas concorrentes no adaptador PostgreSQL.
Operações diferentes concorrentes, como confirmação com correção de
quantidades, permanecem pendentes. A resposta HTTP, a CI e o ambiente
de produção não foram verificados por esse teste.

## Confirmação concorrente com correção de quantidades

- Data da execução: 13/10/2026.
- Teste: EventReturnConcurrencyTest.
- Ambiente: PostgreSQL local na porta 5433, banco materials_return_test.

Duas transações independentes disputaram a gravação do mesmo evento:
uma confirmou a devolução e outra tentou corrigir as quantidades
de 20 recebidos e 15 entregues aos alunos para 22 e 16.

O teste exige confirmação aceita e situação final ENTREGUE.
Se a correção for aceita antes da confirmação, as quantidades finais
devem ser 22, 16 e 6. Se a confirmação impedir a correção baseada no
estado pendente, devem permanecer 20, 15 e 5.

Foram verificadas a preservação da identificação, do curso e do material,
a recusa de nova confirmação e a recusa de correção baseada no estado
original pendente após a devolução confirmada. Os dados próprios
do teste foram removidos ao terminar.

Os três testes de EventReturnConcurrencyTest foram aprovados.
A validação completa local do backend executou 194 testes, sem falhas,
erros ou testes ignorados, e gerou o JAR. Esse total inclui
SevenEventsReportTest, demonstrativo fora do versionamento.

A disputa foi validada na ordem exercitada pelo PostgreSQL.
O teste não força nem comprova a execução das duas ordens possíveis.
A evidência refere-se ao adaptador de persistência; não comprova
isoladamente respostas HTTP, execução da CI ou homologação em produção.

## Validação HTTP do cadastro de materiais

- Data da execução: 13/10/2026.
- Teste: MaterialRegistrationWebTest.
- Ambiente: teste web local com MockMvc e Spring Security.
- Controller, serviço de cadastro e domínio reais; repositório simulado.

Foram aprovados 15 cenários:

- Cadastro válido dos tipos APOSTILA e KIT_ESTOJO, com HTTP 201.
- Código duplicado recusado com HTTP 409, sem salvar material.
- Código ausente, vazio, somente espaços ou acima de 100 caracteres.
- Descrição ausente, vazia ou somente espaços.
- Tipo ausente, nulo ou desconhecido.
- Cadastro sem CSRF recusado com HTTP 403.
- Cadastro sem autenticação recusado com HTTP 401.

Os campos inválidos e o tipo desconhecido retornaram HTTP 400.
Nos casos de validação, autenticação e CSRF recusados, não houve
interação com o repositório. Nos cadastros válidos, foram conferidos
os dados enviados para gravação e a situação ativa.

A validação completa local do backend executou 209 testes, sem falhas,
erros ou testes ignorados, e gerou o JAR. Esse total inclui
SevenEventsReportTest, demonstrativo fora do versionamento.

Essa evidência complementa a homologação manual Docker HTTPS.
Não utiliza banco real nem comprova disputa entre cadastros duplicados,
execução da CI ou homologação em produção. A categoria geral de dados
inválidos e duplicidades permanece parcialmente aprovada.

## Validação HTTP do cadastro de cursos

- Data da execução: 13/10/2026.
- Teste: CourseRegistrationWebTest.
- Ambiente: teste web local com MockMvc e Spring Security.
- Controller, serviço de cadastro e domínio do curso reais;
  repositórios simulados.

Foram aprovados 17 cenários:

- Cadastro com material ativo e composição vazia, com HTTP 201.
- Nome ausente, nulo, vazio ou somente espaços.
- Composição ausente ou nula.
- Código de material nulo, vazio, somente espaços ou acima de 100 caracteres.
- Códigos repetidos na composição.
- Material não cadastrado ou inativo.
- Cadastro sem CSRF, com HTTP 403.
- Cadastro sem autenticação, com HTTP 401.

Os dados inválidos, códigos repetidos e materiais indisponíveis foram
recusados com HTTP 400, sem salvar o curso. Os casos de validação dos
campos, repetição, autenticação e CSRF não acessaram os repositórios.

Nos cadastros válidos, foram conferidos os dados enviados para gravação.
No cadastro com material ativo, o identificador retornado correspondeu
ao curso enviado ao repositório. O material inativo foi simulado para
verificar a regra de recusa do serviço.

A validação completa local do backend executou 226 testes, sem falhas,
erros ou testes ignorados, e gerou o JAR. Esse total inclui
SevenEventsReportTest, demonstrativo fora do versionamento.

Essa evidência complementa a homologação manual Docker HTTPS.
Não utiliza banco real nem representa execução da CI ou homologação
em produção. A categoria geral de dados inválidos e duplicidades
permanece parcialmente aprovada.

## Validação HTTP do cadastro de eventos

- Data da execução: 13/10/2026.
- Teste: EventRegistrationWebTest.
- Ambiente: teste web local com MockMvc e Spring Security.
- Controller, serviço de cadastro e domínio reais;
  repositório de eventos e catálogo de cursos simulados.

Foram aprovados 28 cenários:

- Cadastro com saldo positivo e cadastro com quantidades zero, com HTTP 201.
- Conferência do saldo calculado e das situações NAO_ENTREGUE
  e SEM_MATERIAIS_A_DEVOLVER.
- Número ausente, vazio ou somente espaços.
- Curso ausente ou nulo.
- Itens ausentes, nulos, vazios ou contendo item nulo.
- Código de material ausente, somente espaços ou acima de 100 caracteres.
- Quantidades recebida e entregue ausentes ou negativas.
- Entrega aos alunos acima da quantidade recebida.
- Número duplicado, com HTTP 409.
- Material repetido nos itens.
- Curso inexistente ou inativo.
- Material indisponível na composição.
- Material previsto ausente no evento ou material fora da composição.
- Cadastro sem CSRF, com HTTP 403.
- Cadastro sem autenticação, com HTTP 401.

Dados inválidos e incompatibilidades foram recusados com HTTP 400,
sem salvar o evento. A recusa de entrega acima do recebido foi verificada
na camada web do backend, complementando a observação anterior no navegador.

Os campos inválidos, materiais repetidos, entrega acima do recebido
e pedidos sem autenticação ou CSRF não acessaram o repositório nem
o catálogo. A duplicidade foi recusada antes da consulta ao catálogo.

A validação completa local do backend executou 254 testes, sem falhas,
erros ou testes ignorados, e gerou o JAR. Esse total inclui
SevenEventsReportTest, demonstrativo fora do versionamento.

Essa evidência não utiliza banco real nem comprova cadastros duplicados
simultâneos, execução da CI ou homologação em produção.
A categoria geral de dados inválidos e duplicidades permanece parcial,
até a revisão dos demais casos do contrato.

## Validação HTTP de confirmação e reabertura de devolução

- Data da execução: 13/10/2026.
- Teste: EventReturnWebTest.
- Ambiente: teste web local com MockMvc e Spring Security.
- Controller, serviços de confirmação e reabertura e domínio reais;
  repositório de eventos simulado.

Foram aprovados 14 cenários nas duas rotas:

- Sucesso com HTTP 200, preservando identificação, curso, material
  e quantidades 20 recebidos, 15 entregues aos alunos e 5 a devolver.
- Evento inexistente com HTTP 404, sem atualização.
- Confirmação de evento entregue ou sem materiais a devolver
  recusada com HTTP 409.
- Reabertura de evento pendente ou sem materiais a devolver
  recusada com HTTP 409.
- Falha da atualização condicional retornando HTTP 409.
- Ausência de CSRF retornando HTTP 403.
- Ausência de autenticação retornando HTTP 401.

As situações incompatíveis foram recusadas antes da atualização.
Pedidos sem autenticação ou CSRF não acessaram o repositório.
O conflito de gravação foi simulado; a concorrência real no PostgreSQL
possui evidências separadas nas seções anteriores.

A validação completa local do backend executou 268 testes, sem falhas,
erros ou testes ignorados, e gerou o JAR. Esse total inclui
SevenEventsReportTest, demonstrativo fora do versionamento.

Essa evidência complementa a homologação manual Docker HTTPS.
Não utiliza banco real nem representa execução da CI ou homologação
em produção.

## Recusa de conversões JSON inválidas

- Data da execução: 13/10/2026.
- Testes: EventRegistrationWebTest e EventCorrectionWebTest.

Os testes identificaram que valores fracionários eram convertidos para
inteiros antes da validação. Dois cadastros retornaram HTTP 201 e quatro
correções avançaram até HTTP 409, quando deveriam retornar HTTP 400.

JsonConfiguration passou a desativar ACCEPT_FLOAT_AS_INT no conversor
JSON do Spring MVC, preservando a configuração do mapper existente.
A configuração utiliza configureMessageConverters com ServerBuilder,
sem o método extendMessageConverters marcado para remoção.

Foram acrescentados 13 cenários:

- Quantidades recebida e entregue fracionárias no cadastro.
- Quantidades recebida e entregue acima de Integer no cadastro.
- UUID inválido no cadastro de evento.
- Valores fracionários e acima de Integer nos quatro campos
  de quantidade da correção, incluindo os valores originais.

Os 50 testes dos dois arquivos passaram, com HTTP 400 e sem acesso
aos repositórios nos novos cenários. O cadastro possui agora 33 testes
e a correção possui 17.

Após a atualização da configuração, a validação completa local executou
281 testes, sem falhas, erros ou testes ignorados, e gerou o JAR.
Esse total inclui SevenEventsReportTest, demonstrativo fora do versionamento.

Na verificação manual informada após a atualização Docker, a pesquisa
por DOCKER-COMP-001 gerou PDF contendo somente o evento correspondente,
com 20 recebidos, 15 entregues aos alunos, 5 a devolver e situação
Não entregue, conforme as capturas conferidas.

Os testes de conversão usam MockMvc. A verificação manual do PDF
não comprova isoladamente a recusa de frações no ambiente Docker.
A execução da CI e a homologação em produção permanecem pendentes.

## Validação HTTP adicional da composição de cursos

- Data da execução: 13/10/2026.
- Teste: CourseCompositionWebTest.
- Ambiente: teste web local com MockMvc e Spring Security.
- Controller, serviço de alteração e domínio do curso reais;
  repositórios simulados.

Foram acrescentados 19 cenários aos sete existentes, totalizando
26 testes aprovados:

- Substituição de composição existente por lista vazia, com HTTP 200.
- Nova composição ausente ou nula e composição original nula.
- Códigos nulos, vazios, somente espaços ou acima de 100 caracteres
  nas listas nova e original.
- Códigos repetidos nas listas nova e original.
- Curso inexistente, com HTTP 404.
- Material não cadastrado ou inativo, com HTTP 400.
- Falha da atualização condicional, com HTTP 409.
- UUID inválido na rota, com HTTP 400.

Os campos inválidos e o UUID inválido foram recusados antes de acessar
os repositórios. Nos casos de composição repetida ou material indisponível,
a atualização não foi chamada. A composição original em memória
permaneceu preservada nos cenários verificados.

O material inativo e a falha da gravação foram simulados.
A concorrência real no PostgreSQL possui evidência separada.

A validação completa local do backend executou 300 testes, sem falhas,
erros ou testes ignorados, e gerou o JAR. Esse total inclui
SevenEventsReportTest, demonstrativo fora do versionamento.

Essa evidência não utiliza banco real nem representa execução da CI
ou homologação em produção.

## Validação HTTP adicional da correção de quantidades

- Data da execução: 13/10/2026.
- Teste: EventCorrectionWebTest.
- Ambiente: teste web local com MockMvc e Spring Security.
- Controller, serviço de correção e domínio reais;
  repositório de eventos simulado.

Foram acrescentados nove cenários aos 17 existentes, totalizando
26 testes aprovados:

- Evento inexistente retornando HTTP 404.
- Material fora do evento retornando HTTP 400, conforme a regra atual.
- Cada quantidade original ausente, nula ou negativa retornando HTTP 400.
- Quantidade entregue original acima da recebida original
  retornando HTTP 400.

Nenhum dos novos pedidos recusados chamou a gravação da correção.
Os valores originais inválidos foram recusados antes de consultar
o repositório. Nos cenários com evento original disponível, suas
quantidades e situação permaneceram preservadas.

A validação completa local do backend executou 309 testes, sem falhas,
erros ou testes ignorados, e gerou o JAR. Esse total inclui
SevenEventsReportTest, demonstrativo fora do versionamento.

Essa evidência não utiliza banco real nem representa execução da CI
ou homologação em produção.
