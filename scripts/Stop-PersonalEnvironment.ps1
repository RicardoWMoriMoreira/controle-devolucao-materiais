param(
    [string]$BackupDirectory = (
        Join-Path $env:LOCALAPPDATA "MaterialsReturn\backups\personal"
    )
)

$ErrorActionPreference = "Stop"
$containers = @{}

foreach ($servico in @("frontend", "backend", "database")) {
    $ids = @(
        docker ps -a `
            --filter "label=com.docker.compose.project=materials-return-personal" `
            --filter "label=com.docker.compose.service=$servico" `
            --filter "label=com.docker.compose.oneoff=False" `
            --format '{{.ID}}'
    )

    if ($LASTEXITCODE -ne 0 -or $ids.Count -ne 1) {
        throw "Esperado exatamente um container pessoal do servico $servico."
    }

    $containers[$servico] = $ids[0].Trim()
}

$bancoLigado = docker inspect --format '{{.State.Running}}' `
    $containers["database"]

if ($LASTEXITCODE -ne 0) {
    throw "Consulta do estado do banco falhou."
}

if ($bancoLigado.Trim() -ne "true") {
    throw "Banco parado. Nenhum backup gerado nem container alterado."
}

foreach ($servico in @("frontend", "backend")) {
    docker stop $containers[$servico]

    if ($LASTEXITCODE -ne 0) {
        throw "Encerramento do servico $servico falhou. Banco mantido ligado."
    }
}

& (Join-Path $PSScriptRoot "Backup-Database.ps1") `
    -OutputDirectory $BackupDirectory

docker stop $containers["database"]
if ($LASTEXITCODE -ne 0) {
    throw "Backup concluido, mas o encerramento do banco falhou."
}

Write-Host "Ambiente pessoal encerrado. Backup criado e volume preservado."
