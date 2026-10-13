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
