# Ambiente pessoal de uso local

## Finalidade

Ambiente para uso real por Ricardo Moreira no próprio computador.
Não depende de hospedagem paga nem está publicado na internet.

A configuração está em compose.personal.yaml, com projeto
materials-return-personal e volume próprio para o PostgreSQL.

## Acesso e execução

- Endereço: https://localhost:8443.
- Usuário inicial: ricardo.
- Docker Desktop deve estar iniciado com Engine Linux.
- Os certificados locais devem existir na pasta .certs.
- As imagens do backend e frontend devem estar disponíveis.

As variáveis PERSONAL_ADMIN_PASSWORD e PERSONAL_RUNTIME_PASSWORD
precisam estar configuradas no terminal para interpretar o Compose.
São, respectivamente, as senhas de materials_admin e materials_runtime.
Não são a senha de login do usuário ricardo.

As variáveis definidas no processo não permanecem após fechar o terminal.
Em um novo terminal, informe novamente as senhas antes dos comandos.
Não coloque senhas no Git ou neste documento.

Execute os comandos na raiz do projeto.

Para iniciar em um novo terminal:

    .\scripts\Start-PersonalEnvironment.ps1

O script solicita as senhas existentes do administrador e da aplicação
quando as variáveis não estão configuradas. Inicia os serviços e restaura
os valores anteriores das variáveis ao terminar, inclusive em caso de erro.
Não grava senhas em arquivos.

Se as variáveis já estiverem configuradas, também é possível executar:

    docker compose -f compose.personal.yaml up -d --wait --wait-timeout 90

Para consultar:

    docker compose -f compose.personal.yaml ps

Para encerrar com backup, primeiro salve os formulários e feche
a aba do sistema. Depois execute:

    .\scripts\Stop-PersonalEnvironment.ps1

O script para frontend e backend, gera o backup e então para o banco.
Não exige variáveis de senha e preserva containers e volume.

Se o backup falhar, o banco permanece ligado; frontend e backend
já podem estar parados. Confira o erro antes de tentar novamente.

Se o banco já estiver parado, o script informa que nenhum backup
foi gerado e não altera os containers.

Com as variáveis configuradas, também é possível parar diretamente,
sem gerar backup:

    docker compose -f compose.personal.yaml stop

Não use down --volumes nesse ambiente: esse comando remove o volume
que armazena os dados reais.

Os serviços usam restart: unless-stopped. A disponibilidade depende
do computador e do Docker Desktop em execução.

## Banco e credenciais

O banco materials_return usa três papéis separados:

- materials_admin: administração do PostgreSQL.
- materials_migrator: proprietário do banco, schema e tabelas;
  usado para aplicar migrações.
- materials_runtime: conta restrita utilizada pelo backend.

O backend recebe apenas a senha de materials_runtime.
Flyway e bootstrap de usuário ficam desabilitados na execução habitual.

O papel de migrações permaneceu com NOLOGIN após a preparação.
Uma atualização que exija migrações deve habilitar esse papel,
executar o comando independente e desabilitar o login novamente.

Os arquivos SQL e o procedimento de migração estão descritos em
[Permissões do banco](database-permissions.md).

Somente o frontend publica portas, limitadas a 127.0.0.1.
Backend e banco não publicam portas no computador.

## Preparação realizada em 13/10/2026

- Criado um volume novo, sem copiar os registros de teste.
- Criados os papéis e preparado o schema pelos arquivos SQL.
- Aplicadas V1 a V6 pelo comando independente de migração.
- Concedidas as permissões às seis tabelas de negócio.
- Criado o usuário ricardo por bootstrap temporário.
- Removido o container de bootstrap.
- Iniciado o ambiente habitual com conta restrita e HTTPS.
- Confirmados login, F5, logout e nova entrada pelo usuário.
- Confirmadas listagens vazias de materiais, cursos e eventos.
- Removido o projeto Docker antigo materials-return-local e seu volume.

Após a troca, o banco pessoal continha um usuário ativo e zero
materiais, cursos e eventos.

A remoção do volume antigo apagou os bancos de teste e validação
armazenados nele. Não apagou os backups existentes no Windows nem
o PostgreSQL local utilizado pelos testes Maven.

## Backup e recuperação

Os scripts Backup-Database.ps1 e Restore-Database.ps1 usam
o container pessoal e materials_admin. Identificam o container pelos
labels do Docker e funcionam sem variaveis de senha no terminal.

O primeiro backup foi restaurado em banco separado e recuperou
o usuário ativo, as seis migrações e as contagens vazias de negócio.

Consulte [Backup e restauração](backup-restore.md).

A restauração de teste não configura proprietários e grants para
substituir o banco de uso real. A recuperação operacional exige
reaplicar a configuração dos papéis e permissões apropriadas.

## Pendências operacionais

- Automatizar o agendamento e a aplicacao da retencao; a previa ja esta disponivel.
- Manter uma cópia de backup fora do computador.
- Validar a recuperação com dados reais após o início do uso.
- Preparar um procedimento de atualização das imagens e migrações.

A hospedagem pública permanece como etapa futura.
A CI ainda depende da liberação da conta GitHub.

## Validação do comando de inicialização

Em 13/10/2026, Start-PersonalEnvironment.ps1 foi executado em uma
nova janela do PowerShell, com as duas variáveis de senha ausentes.

O script solicitou as credenciais, concluiu o comando de inicialização
e exibiu o endereço da aplicação. Os serviços já estavam em execução.

As verificações posteriores confirmaram que PERSONAL_ADMIN_PASSWORD
e PERSONAL_RUNTIME_PASSWORD não permaneceram definidas no terminal.

Essa execução verificou o uso com serviços já iniciados.
Não representa teste de reinicialização do computador.

## Validação de encerramento e reinicialização

Em 13/10/2026, Stop-PersonalEnvironment.ps1 encerrou frontend e backend,
gerou um backup de 14582 bytes e depois encerrou o banco.

Os três containers ficaram parados. O volume foi preservado.
O arquivo de backup foi mantido fora do repositório.

Start-PersonalEnvironment.ps1 reiniciou os serviços.
A consulta SQL confirmou Ricardo Moreira, usuário ricardo ativo,
e zero materiais, cursos e eventos.

Essa execução verificou o ciclo de parada e partida dos containers.
Não representa reinicialização do Windows nem teste dos caminhos
de falha do backup.
