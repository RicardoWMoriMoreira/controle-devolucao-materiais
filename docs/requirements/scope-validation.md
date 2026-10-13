# Escopo funcional e matriz de validação

## Referências

- [Contrato da API](../api/README.md)
- [Cursos e composição](RF-002-RF-004-cursos.md)
- [Cadastro de materiais](RF-003-cadastro-materiais.md)
- [Validação Docker HTTPS](../operations/validation-docker-e2e.md)

Este documento consolida o comportamento registrado no contrato atual.
Não cria novas rotas, regras ou identificadores RF.

## Materiais

- Cadastrar código único, descrição e tipo APOSTILA ou KIT_ESTOJO.
- Recusar campos obrigatórios inválidos e códigos duplicados.
- Consultar materiais e filtrar por situação.
- Inativar e reativar preservando identificação e histórico.
- Recusar transições incompatíveis e informar conflitos detectados.

## Cursos e composição

- Cadastrar nome e lista de materiais existentes e ativos.
- Permitir composição vazia, sem códigos repetidos.
- Substituir a composição completa.
- Exigir a composição original na alteração e recusar com 409 quando
  seus códigos diferirem dos atuais, independentemente da ordem.
- Preservar os itens de eventos anteriores após alterar a composição.
- Inativar e reativar preservando identificação e composição.
- Reativar um curso não reativa seus materiais.
- A composição representa materiais previstos, não quantidades realizadas.

## Eventos e quantidades

- Cadastrar número único informado pelo usuário.
- Exigir curso existente e ativo e composição disponível.
- Informar todos e somente os materiais previstos, sem repetição.
- Exigir pelo menos um item.
- Recebido e entregue aos alunos são inteiros não negativos.
- Entregue aos alunos não pode superar recebido.
- A quantidade a devolver é calculada pela API.
- Consultar eventos e filtrar por situação.
- Corrigir quantidades e recalcular saldo e situação.
- Exigir as quantidades originais do material na correção e recusar
  com 409 quando elas diferirem dos valores atuais.
- Para corrigir evento Entregue, primeiro reabrir a devolução.

## Devoluções

- Confirmar a devolução de todos os materiais do evento juntos.
- Confirmar somente eventos na situação Não entregue.
- Reabrir somente eventos na situação Entregue.
- Recusar transições incompatíveis e conflitos detectados.
- Usar Sem materiais a devolver quando todos os saldos forem zero.

## Relatórios

- Gerar PDF combinando situação e pesquisa parcial por número.
- Ignorar diferenças de maiúsculas/minúsculas e espaços nas extremidades
  da pesquisa por número.
- Exibir evento, curso, descrição, quantidades e situação.
- Preservar a consulta de eventos históricos.
- Paginar o conteúdo, repetindo cabeçalhos e identificação quando necessário.
- Gerar mensagem de ausência de eventos quando não houver correspondências.

## Autenticação e interface

- Autenticar por sessão e proteger alterações com CSRF.
- Permitir consulta do token CSRF antes do login.
- Identificar usuário autenticado e encerrar a sessão.
- Solicitar autenticação quando a sessão expirar.
- Limitar a consulta inicial de sessão a dez segundos e permitir nova tentativa.
- Proteger alterações não salvas e bloquear navegação durante operações.
- Preservar o rascunho do cadastro de eventos durante o download do PDF.
- Usar HTTPS e cookie Secure no perfil prod.

## Matriz de homologação manual Docker HTTPS

Aprovação nesta matriz significa execução manual no ambiente local.
Não representa cobertura automatizada integral nem aprovação em produção.
As evidências detalhadas estão em ../operations/validation-docker-e2e.md.

| Cenário | Estado | Evidência |
| --- | --- | --- |
| Login, F5, logout e nova entrada | Aprovado | Confirmação manual registrada |
| Cadastro de curso com material | Aprovado | Fluxo Docker HTTPS |
| Cadastro de evento e cálculo do saldo | Aprovado | Fluxo Docker HTTPS |
| Correção de quantidades pendentes | Aprovado | Fluxo Docker HTTPS |
| Confirmação da devolução | Aprovado | Fluxo Docker HTTPS |
| PDF com pesquisa e situação pendente/entregue | Aprovado | Fluxo Docker HTTPS |
| Consulta dos dados após F5 | Aprovado | Fluxo Docker HTTPS |
| Reabertura e nova confirmação da devolução | Aprovado | Homologação adicional |
| Evento com todos os saldos iguais a zero | Aprovado | Homologação adicional |
| Inativação e reativação de materiais e cursos | Aprovado | Homologação adicional |
| Evento anterior preservado após alterar composição | Aprovado | Homologação adicional |
| PDF sem correspondências | Aprovado | Homologação adicional |
| Dados inválidos e duplicidades pela interface | Casos selecionados aprovados | Casos descritos no registro detalhado |
| Correção com formulário desatualizado | Aprovado | Teste manual com duas abas |
| Composição com formulário desatualizado | Aprovado | Teste manual com duas abas |

## Evidências automatizadas locais

Última validação completa do backend em 13/10/2026:
309 testes, sem falhas, erros ou testes ignorados, com geração do JAR.

O total inclui SevenEventsReportTest, demonstrativo fora do versionamento.
Esse total não deve ser atribuído integralmente ao código versionado.

| Área | Evidência | Alcance |
| --- | --- | --- |
| Cadastro de materiais | MaterialRegistrationWebTest: 15 cenários | Sucesso, duplicidade, campos inválidos, autenticação e CSRF |
| Cadastro de cursos | CourseRegistrationWebTest: 17 cenários | Sucesso, composição vazia, dados inválidos e materiais indisponíveis |
| Cadastro de eventos | EventRegistrationWebTest: 33 cenários | Composição, duplicidade, quantidades, conversão JSON e segurança |
| Alteração de composição | CourseCompositionWebTest: 26 cenários | Sucesso, campos inválidos, recursos indisponíveis e conflitos |
| Correção de quantidades | EventCorrectionWebTest: 26 cenários | Sucesso, dados inválidos, conversão JSON, evento inexistente e conflitos |
| Confirmação e reabertura | EventReturnWebTest: 14 cenários | Sucesso, situações incompatíveis, evento inexistente e segurança |
| Correções simultâneas | EventCorrectionConcurrencyTest | Uma correção aceita e outra recusada no PostgreSQL |
| Composições simultâneas | CourseCompositionConcurrencyTest | Uma alteração aceita e composição vencedora preservada |
| Confirmações e reaberturas simultâneas | EventReturnConcurrencyTest | Uma operação aceita em cada disputa entre operações iguais |
| Confirmação concorrente com correção | EventReturnConcurrencyTest | Estado final consistente na ordem exercitada |

Os testes web usam MockMvc, componentes reais e portas simuladas.
Os testes de concorrência utilizam o PostgreSQL local e o banco
materials_return_test. Esses tipos de evidência são complementares.

Testes de domínio, serviços, persistência, autenticação e PDF também
integram a suíte. A tabela destaca os grupos revisados nesta rodada;
não é um inventário completo dos testes.

O frontend teve 41 testes aprovados, além de build e lint, na última
execução registrada para essa camada.

## Encerramento desta rodada funcional

Os quatro grupos planejados nesta rodada foram verificados:
transições HTTP de devolução, conversão dos dados de entrada,
alteração de composição e correção de quantidades.

A revisão identificou e corrigiu a conversão indevida de quantidades
fracionárias para inteiros. O contrato exige sua recusa com HTTP 400.

Esta rodada local está concluída dentro do alcance documentado.
Não significa ausência de defeitos, cobertura integral ou liberação
para produção.

## Limitações das evidências e próximas etapas

- Cadastros duplicados simultâneos não foram comprovados pelos testes web.
- A disputa entre confirmação e correção não força as duas ordens possíveis.
- Outros cruzamentos concorrentes de operações não possuem comprovação integral.
- A recusa de frações foi testada com MockMvc; a verificação manual do PDF
  não comprova isoladamente essa recusa no Docker.
- A comparação de formulários antigos utiliza valores ou códigos,
  sem contador de versão; mudanças revertidas podem não ser detectadas.
- Revisão de segurança e configuração de produção permanecem pendentes.
- A execução da CI permanece bloqueada pela situação da conta GitHub.
- Hospedagem, implantação pública e homologação hospedada permanecem pendentes.
- Backups automáticos com cópia externa, monitoramento, procedimentos de
  atualização e retorno de versão e manual do usuário permanecem pendentes.

## Limites do escopo atual

- Não há cadastro público de usuários; o inicial usa bootstrap explícito.
- As listagens não possuem paginação.
- A confirmação da devolução é por evento, sem devolução parcial por item.
- O formulário de composição envia os códigos originalmente abertos.
  A proteção compara conjuntos de códigos, sem contador de versão;
  alterações revertidas aos mesmos códigos não são identificadas.
- Rascunhos ficam na memória da página, sem salvamento automático.
- Papéis e permissões distintos não foram definidos nesta revisão.
- CI publicada, mas execução pendente da liberação da conta GitHub.
- Implantação pública e homologação no ambiente hospedado permanecem pendentes.
