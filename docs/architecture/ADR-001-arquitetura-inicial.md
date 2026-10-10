# ADR-001 — Arquitetura inicial

## Status
Aceita.

## Decisão
Construir um monólito modular com arquitetura hexagonal e limpa.

## Organização
- Domínio: modelos e regras de negócio em Java puro.
- Aplicação: casos de uso que coordenam as operações.
- Portas: contratos de entrada e saída.
- Adaptadores: REST, persistência PostgreSQL e geração de PDF.
- Configuração: integração dos componentes com Spring Boot.

## Limites
- O domínio não depende de Spring, JPA, HTTP ou PDF.
- Os adaptadores dependem dos contratos do núcleo.
- A aplicação acessa a persistência por portas.
- Os módulos expõem operações sem permitir acesso direto
  aos detalhes internos uns dos outros.

## Módulos iniciais
- Catálogo: cursos, materiais e composição dos cursos.
- Eventos: recebimento, entrega aos alunos e devolução.
- Acesso: autenticação e autorização.

## Consequências
- Uma única aplicação backend para executar e implantar.
- Regras de negócio testáveis sem banco ou servidor web.
- Separação exige contratos e conversão de dados.
