param(
    [string]$OutputDirectory = (Join-Path $env:LOCALAPPDATA "MaterialsReturn\backups")
)

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path $PSScriptRoot -Parent
$composeArgs = @("-f", "compose.yaml", "-f", "compose.https.yaml")

function Assert-Command([string]$Message) {
    if ($LASTEXITCODE -ne 0) {
        throw "$Message (codigo $LASTEXITCODE)."
    }
}

Push-Location $projectRoot
try {
    if ([string]::IsNullOrWhiteSpace($env:COMPOSE_DB_PASSWORD)) {
        throw "Configure COMPOSE_DB_PASSWORD neste terminal."
    }

    $container = docker compose @composeArgs ps -q database
    Assert-Command "Consulta do container falhou"
    if ([string]::IsNullOrWhiteSpace($container)) {
        throw "Container database nao encontrado."
    }
    $container = $container.Trim()

    $id = (Get-Date -Format "yyyyMMdd-HHmmss") + "-" +
        [guid]::NewGuid().ToString("N").Substring(0, 8)

    $remoteFile = "/tmp/materials-return-$id.dump"
    New-Item -ItemType Directory -Path $OutputDirectory -Force | Out-Null
    $localFile = Join-Path (Resolve-Path $OutputDirectory).Path "materials-return-$id.dump"

    try {
        docker exec $container pg_dump -U materials_app -d materials_return -Fc -f $remoteFile
        Assert-Command "Geracao do backup falhou"

        $archiveList = docker exec $container pg_restore --list $remoteFile
        Assert-Command "Leitura do arquivo gerado falhou"
        if (-not $archiveList) {
            throw "Listagem do arquivo gerado esta vazia."
        }

        docker cp "${container}:$remoteFile" $localFile
        Assert-Command "Copia do backup para o Windows falhou"

        $file = Get-Item $localFile
        if ($file.Length -eq 0) {
            throw "Arquivo copiado esta vazio."
        }

        Write-Host "Backup criado: $localFile"
        Write-Host "Tamanho: $($file.Length) bytes"
        Write-Host "SHA256: $((Get-FileHash $localFile -Algorithm SHA256).Hash)"
        Write-Host "A recuperacao deve ser validada com Restore-Database.ps1."
    } finally {
        docker exec $container rm -f $remoteFile | Out-Null
        if ($LASTEXITCODE -ne 0) {
            Write-Warning "Nao foi possivel remover o arquivo temporario do container."
        }
    }
} finally {
    Pop-Location
}
