# Backup e restauração do PostgreSQL Docker

## Pré-requisitos

- Docker Desktop iniciado com Engine Linux.
- Serviço database do Compose em execução.
- Ambiente pessoal definido por compose.personal.yaml em execução.
- Permissão para executar comandos Docker no computador.

Os scripts identificam o container em execução pelos labels do projeto
materials-return-personal e do serviço database. Exigem exatamente
um container correspondente e não precisam interpretar o Compose.

Não exigem PERSONAL_ADMIN_PASSWORD ou PERSONAL_RUNTIME_PASSWORD.
Executam as ferramentas PostgreSQL dentro do container, com
materials_admin e a configuração de autenticação local já existente.

Os scripts localizam o projeto pela pasta scripts.
Execute os exemplos abaixo na raiz do projeto.

## Gerar backup

Execute:

    .\scripts\Backup-Database.ps1

Por padrão, os arquivos ficam em:

    %LOCALAPPDATA%\MaterialsReturn\backups\personal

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

pg_dump copia um banco, não os papéis e demais objetos globais
do servidor PostgreSQL. Os scripts atuais usam materials_admin,
no ambiente definido por compose.personal.yaml.

A recuperação para uso real também exige preparar os papéis,
proprietários e grants, conforme database-permissions.md.
A restauração de teste não executa essa preparação.

O procedimento ainda não configura agendamento ou retenção.

As permissões e os proprietários originais não são reaplicados
nessa restauração de teste.

Os scripts removem seus arquivos temporários do contêiner.
Uma interrupção abrupta pode impedir essa limpeza.

## Validação histórica no ambiente de testes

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

## Validação do ambiente pessoal

Em 13/10/2026, os scripts foram adaptados para compose.personal.yaml
e para o papel administrativo materials_admin.

O primeiro backup pessoal foi salvo fora do repositório,
com 14582 bytes e SHA256:
6022408F05414FFCD43C61AA9E6B3A14F4070C2CD88AD8CDF46C07F591586B05.

A restauração no banco separado
materials_restore_personal_20261013_160926_ddbeda07 recuperou:

- Ricardo Moreira, usuário ricardo, ativo.
- Zero materiais, cursos e eventos.
- Seis migrações aprovadas no histórico do Flyway.

O banco materials_return usado pela aplicação não foi alterado.
O arquivo de backup e o banco restaurado foram preservados.

Essa evidência confirma a restauração SQL do estado inicial pessoal.
Não inclui autenticação pela aplicação conectada à cópia restaurada
nem recuperação de registros de negócio, ainda inexistentes nesse banco.

## Backup e restauração sem variáveis de senha

Em 13/10/2026, os dois scripts foram executados em um terminal sem
PERSONAL_ADMIN_PASSWORD e PERSONAL_RUNTIME_PASSWORD.

O backup gerado foi restaurado no banco separado
materials_restore_noenv_20261013_161621_d2593049.

A consulta confirmou Ricardo Moreira, usuário ricardo ativo,
e zero materiais, cursos e eventos. O banco da aplicação foi preservado.

Essa execução confirmou o funcionamento dos scripts por identificação
direta do container pessoal. A configuração de autenticação do
PostgreSQL não foi alterada.

## Cópia manual no OneDrive conferida

Em 14/10/2026, o backup
materials-return-20261013-161924-5ba59706.dump foi carregado manualmente
pelo navegador na pasta MaterialsReturn/backups do OneDrive pessoal.

O arquivo foi baixado novamente para Downloads.
Seu SHA256 correspondeu ao original:

CC9F8837FC138A475BBC0D7DEF8C3E6F79F79D1C7437694E2228DADEA3E51AAE

Essa comparação confirma a integridade da cópia enviada à nuvem.
O backup original local foi preservado.

A sincronização automática do aplicativo OneDrive permanecia pendente.
Copiar um arquivo para a pasta local do OneDrive não comprova seu envio.
Até resolver essa pendência, os novos backups devem ser carregados
manualmente e sua presença online deve ser conferida.

A cópia na nuvem não substitui a validação de restauração.
A retenção dos arquivos ainda não foi automatizada.

## Organização e prévia de retenção

Os scripts Backup-Database.ps1 e Stop-PersonalEnvironment.ps1
usam por padrão a pasta:

    %LOCALAPPDATA%\MaterialsReturn\backups\personal

Os três backups pessoais iniciais foram movidos para essa pasta.
Os antigos backups de validação ficaram fora dela.
A cópia manual conferida no OneDrive foi preservada.

Para consultar a prévia:

    .\scripts\Get-BackupRetentionPlan.ps1 | Format-Table Name, Action, Reason -AutoSize

A regra mantém todos os backups dos últimos 30 dias e, no mínimo,
os 10 mais recentes, usando LastWriteTime como referência.

O script consulta somente arquivos diretamente na pasta indicada,
com nomes no padrão materials-return-AAAAMMDD-HHMMSS-identificador.dump.
Não percorre subpastas e não altera arquivos locais ou no OneDrive.

Arquivos fora do prazo e dos 10 mais recentes são apresentados como
candidatos a remoção. Nenhuma exclusão é executada.

Em 14/10/2026, um novo backup foi gerado no destino padrão,
com 14582 bytes. A prévia classificou os quatro backups pessoais
como Manter.

A exclusão automática, o agendamento e a sincronização automática
com o OneDrive permanecem pendentes.

## Backup diário pelo Agendador do Windows

A tarefa MaterialsReturn-PersonalBackup foi configurada para execução
diária às 18:30, no horário local do Windows.

Executa scripts/Invoke-ScheduledBackup.ps1 em PowerShell separado,
sem perfil, sem interação e com janela oculta. Usa a conta Windows
que registrou a tarefa, com logon Interactive e RunLevel Limited.

O computador precisa estar ligado, a sessão do usuário aberta,
o Docker disponível e o banco pessoal em execução.

A configuração permite execução em bateria, impede instâncias
simultâneas da mesma tarefa e limita cada execução a dez minutos.
Em caso de falha, prevê três novas tentativas, com intervalo
de dez minutos. StartWhenAvailable permite tentar executar
após um horário perdido, quando houver disponibilidade.

O script registra a execução em:

    %LOCALAPPDATA%\MaterialsReturn\logs\scheduled-backup-*.log

Código zero indica conclusão do backup.
Código diferente de zero indica falha e exige conferência do log.

Para consultar a tarefa:

    Get-ScheduledTaskInfo -TaskName "MaterialsReturn-PersonalBackup" -TaskPath "\" | Format-List NextRunTime, LastRunTime, LastTaskResult

Para acionar manualmente pelo Agendador:

    Start-ScheduledTask -TaskName "MaterialsReturn-PersonalBackup" -TaskPath "\"

Para desabilitar o agendamento:

    Disable-ScheduledTask -TaskName "MaterialsReturn-PersonalBackup" -TaskPath "\"

### Validação em 14/10/2026

O comando foi testado primeiro em um processo PowerShell separado,
com código zero e log de sucesso.

A tarefa registrada foi acionada manualmente pelo Agendador.
LastRunTime confirmou 09:41:38 e LastTaskResult retornou zero.

O log confirmou um novo backup em backups/personal, com 14582 bytes.
NextRunTime indicou 14/10/2026 às 18:30.

Esse teste comprova a execução pelo Agendador quando acionada manualmente.
A execução automática no horário diário ainda não foi observada.
As novas tentativas após falha também não foram verificadas.

A tarefa foi registrada neste computador; o Git versiona o script
e esta documentação, mas não instala a tarefa em outro computador.

O backup agendado não encerra os serviços, não exclui arquivos
e não envia backups ao OneDrive.
O envio à nuvem permanece manual enquanto a sincronização estiver pendente.

## Execução automática e restauração confirmadas em 14/10/2026

A tarefa MaterialsReturn-PersonalBackup executou automaticamente
às 18:30:01, com LastTaskResult igual a zero.
O log registrou a geração do backup entre 18:30:05 e 18:30:07.

Arquivo: materials-return-20261014-183006-6e1dbcfe.dump
Tamanho: 15864 bytes.
SHA256: 1F6EFAC375FB515FEB8D37D86E1514206524FC92652B19D629032ED706548F82

O hash local foi conferido antes da restauração no banco separado
materials_restore_scheduled_20261014_184435_8a81ed04.

A cópia restaurada apresentou:

- 1 usuário.
- 6 materiais.
- 6 cursos.
- 13 composições de cursos.
- 17 eventos.
- 35 itens de eventos.
- 6 migrações aprovadas.

As contagens corresponderam à conferência anterior do banco pessoal.
O banco materials_return não foi substituído.

Essa validação confirma a execução automática observada e a restauração
SQL do backup com as contagens esperadas. Não compara todos os campos
dos registros nem testa o login da aplicação na cópia restaurada.
O envio desse novo arquivo ao OneDrive não foi confirmado.
