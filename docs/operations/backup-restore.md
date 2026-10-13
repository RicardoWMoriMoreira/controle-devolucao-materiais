# Backup e restauração do PostgreSQL Docker

## Pré-requisitos

- Docker Desktop iniciado com Engine Linux.
- Serviço database do Compose em execução.
- COMPOSE_DB_PASSWORD configurada no terminal com a senha do banco Docker.

Os scripts localizam o projeto pela pasta scripts.
Execute os exemplos abaixo na raiz do projeto.

## Gerar backup

Execute:

    .\scripts\Backup-Database.ps1

Por padrão, os arquivos ficam em:

    %LOCALAPPDATA%\MaterialsReturn\backups

Para escolher outra pasta:

    .\scripts\Backup-Database.ps1 -OutputDirectory "C:\Backups\MaterialsReturn"

O script usa pg_dump no formato CUSTOM, verifica a listagem do arquivo
e copia o backup com docker cp. Não redireciona dados binários pelo PowerShell.

A saída informa caminho, tamanho e SHA256. O hash permite comparar
a integridade das cópias; não substitui um teste de restauração.

## Restaurar em banco separado

Informe o caminho completo do arquivo gerado:

    .\scripts\Restore-Database.ps1 -BackupPath "C:\Backups\MaterialsReturn\arquivo.dump"

O script cria automaticamente um banco com nome único iniciado
por materials_restore_. Opcionalmente, informe -DatabaseName com esse prefixo.

Um banco existente não é substituído. A aplicação continua conectada
a materials_return. A restauração ocorre em uma única transação
e é interrompida em caso de erro.

O script consulta a quantidade de materiais após restaurar.
Confira também os registros esperados para validar a recuperação.
Os bancos restaurados permanecem disponíveis após o teste.

## Proteção e limites

O backup contém dados da aplicação, incluindo hashes de senha.
Não versione os arquivos nem compartilhe seu conteúdo.
Use uma pasta fora do repositório.

Guarde cópias protegidas em outro dispositivo ou armazenamento:
uma cópia no mesmo computador não protege contra a perda dele.

pg_dump copia um banco, não os usuários e demais objetos globais
do servidor PostgreSQL. Este procedimento depende do usuário
materials_app já existente e não configura agendamento ou retenção.

As permissões e os proprietários originais não são reaplicados
nessa restauração de teste.

Os scripts removem seus arquivos temporários do contêiner.
Uma interrupção abrupta pode impedir essa limpeza.

## Validação realizada

Os dois scripts foram executados no ambiente Docker local.
O backup salvo no Windows foi restaurado em banco separado.
A consulta confirmou DOCKER-PERSIST-001 com descrição, tipo
e situação ativa corretos, sem alterar o banco da aplicação.

Também foi iniciado um backend temporário conectado ao banco restaurado.
O Flyway reconheceu o esquema atualizado e a aplicação iniciou normalmente.
Uma interface HTTPS temporária na porta 8444 permitiu autenticar
com o usuário recuperado e consultar o material pela aplicação.

Após a validação, os contêineres temporários foram encerrados e removidos.
O banco restaurado e o arquivo de backup foram preservados.
A aplicação principal continuou disponível na porta 8443.

Essa validação confirma a recuperação do usuário e do material testados;
não representa uma verificação completa de todos os dados e funcionalidades.
