# Revisão de segurança do ambiente pessoal — 14/10/2026

## Escopo e limites

Revisão manual do código disponibilizado, consultas de configuração,
testes HTTP e análises de dependências e imagens com npm audit,
Docker Scout e govulncheck.

Não constitui teste de penetração completo nem garantia de ausência
de vulnerabilidades. Resultados dependem da cobertura das ferramentas
e das bases de vulnerabilidades consultadas na data.

## Controles verificados

- Portas do frontend publicadas somente em 127.0.0.1.
- Backend e PostgreSQL sem portas publicadas no computador.
- Rotas de dados consultadas sem autenticação retornaram HTTP 401.
- Requisições POST testadas sem CSRF retornaram HTTP 403.
- Cookie de sessão com Secure, HttpOnly e SameSite=Lax.
- materials_runtime sem privilégios administrativos, criação de schema
  ou TRUNCATE; sem acesso à tabela de histórico do Flyway.
- materials_migrator com login desabilitado.
- Conexões PostgreSQL pela rede Docker exigem SCRAM.
- Autenticação local no container permanece trust, utilizada pelos
  scripts administrativos e de backup.
- ACL dos backups locais limitada ao usuário Windows, SYSTEM
  e Administradores.

## Atualização do backend

Tomcat atualizado para 11.0.25 e Jackson 3 para 3.1.7.
O executável Pebble, não utilizado pelo backend, foi removido.

A validação Maven local concluiu 309 testes sem falhas ou erros.
A imagem candidata iniciou contra uma cópia restaurada do banco.
Após a atualização principal, foram conferidos login, consultas,
totais, PDF, saída e nova entrada.

O Scout deixou de apontar os problemas Java anteriores, mas continuou
listando 13 apontamentos associados ao Pebble, apesar de o arquivo
estar ausente no sistema de arquivos final.

A análise separada do sistema de arquivos exportado não encontrou
pacotes vulneráveis, porém indexou 158 pacotes, contra 298 na análise
da imagem. As coberturas não são equivalentes; a divergência permanece
registrada, sem conclusão de ausência total de vulnerabilidades.

## Atualização do frontend

Removidos os módulos Nginx XSLT, njs e image-filter, não utilizados.
As dependências libxml2 e libexpat foram removidas automaticamente.
zlib atualizado para 1.3.2-r1.

A candidata final foi construída com npm run check.
O Scout indexou 43 pacotes e não detectou pacotes vulneráveis.
A configuração HTTPS foi validada antes da atualização.
O identificador da imagem em execução correspondeu à candidata.
Login, listagens, totais e PDF funcionaram após a troca.

## Cabeçalhos HTTPS

Confirmados na resposta da página:

- X-Content-Type-Options: nosniff.
- X-Frame-Options: DENY.
- Referrer-Policy: same-origin.
- Content-Security-Policy em modo de bloqueio.

A CSP foi observada inicialmente em Report-Only.
Após ativação, login, listagens, totais e PDF foram testados.
Nenhuma violação de CSP ficou visível no Console apresentado.
Estilos inline permanecem permitidos por compatibilidade.
Isso não comprova resistência a todos os cenários de injeção.

## Imagem do PostgreSQL

A imagem postgres:18 permaneceu inalterada, com 122 apontamentos
em 24 pacotes no Scout.

Sessenta apontamentos estão associados ao gosu 1.19.
Seu SHA256 corresponde ao binário oficial Linux amd64:
52c8749d0142edd234e9d6bd5237dff2d81e71f43537e2f4f66f75dd4b243dd0

O código oficial da versão 1.19 foi analisado com Go 1.24.6
e o wrapper govulncheck do projeto. A execução terminou com código
zero e não identificou chamadas às funções vulneráveis.
Essa evidência delimita a aplicabilidade; não altera o relatório Scout.

Os outros 62 apontamentos Debian permanecem pendentes de avaliação
individual. libxml2 e zlib são dependências diretas do PostgreSQL
e não foram removidas.

Não foram encontrados bindings python3-libxml2 instalados,
linguagem Python habilitada ou colunas XML no banco da aplicação.
Essas ausências não descartam todos os cenários das bibliotecas.

A simulação de atualização ofereceu somente liblzma5 e xz-utils.
Nenhuma atualização foi aplicada ao banco real.

## Backup e recuperação

O backup automático das 18:30 foi gerado e restaurado em banco separado.
Foram conferidos hash e contagens de sete grupos de registros.
O arquivo enviado manualmente ao OneDrive foi baixado novamente
e apresentou SHA256 igual ao original.

As evidências detalhadas estão em backup-restore.md.

## Pendências

- Avaliar individualmente os 62 apontamentos Debian restantes.
- Esclarecer a divergência de inventário do Pebble no backend.
- Avaliar limitação de tentativas de login e limites de recursos.
- Planejar proteção dos backups e do disco em repouso:
  a criptografia do dispositivo estava desativada na consulta realizada.
- Backend CI #48 e Frontend CI #48 aprovados no commit 775e08d: 308 testes no backend e 41 no frontend; build e lint do frontend concluidos.
- Repetir as análises periodicamente e após novas atualizações.

A revisão não autoriza publicar o ambiente na internet sem uma
avaliação específica para essa nova exposição.
