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

## Matriz de homologação Docker HTTPS

Aprovação nesta matriz significa teste manual no ambiente local.
Não representa cobertura automatizada integral nem aprovação em produção.

| Cenário | Estado | Evidência |
| --- | --- | --- |
| Login, F5, logout e nova entrada | Aprovado | Execução manual confirmada em 12/10/2026 |
| Cadastro de curso com material | Aprovado | validation-docker-e2e.md |
| Cadastro de evento e cálculo do saldo | Aprovado | validation-docker-e2e.md |
| Correção de quantidades pendentes | Aprovado | validation-docker-e2e.md |
| Confirmação da devolução | Aprovado | validation-docker-e2e.md |
| PDF com pesquisa e situação pendente/entregue | Aprovado | validation-docker-e2e.md |
| Consulta dos dados após F5 | Aprovado | validation-docker-e2e.md |
| Reabertura e nova confirmação da devolução | Aprovado | validation-docker-e2e.md, testes adicionais |
| Evento com todos os saldos iguais a zero | Aprovado | validation-docker-e2e.md, testes adicionais |
| Inativação e reativação de materiais e cursos | Aprovado | validation-docker-e2e.md, testes adicionais |
| Evento anterior preservado após alterar composição | Aprovado | validation-docker-e2e.md, testes adicionais |
| PDF sem correspondências | Aprovado | validation-docker-e2e.md, testes adicionais |
| Recusa de dados inválidos e duplicidades | Parcialmente aprovado | Cadastros de materiais e cursos cobertos por 15 e 17 testes web; entrega acima do recebido e número de evento duplicado verificados; demais casos pendentes |
| Composição alterada com formulário desatualizado | Aprovado | Teste manual com duas abas no Docker HTTPS e testes automatizados |
| Conflitos concorrentes | Parcialmente verificado | Correções, composições, confirmações e reaberturas simultâneas verificadas no PostgreSQL; disputa entre confirmação e correção verificada na ordem exercitada; formulários desatualizados recusados; demais cenários pendentes |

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
