param(
    [Parameter(Mandatory = $true)]
    [string]$BackupPath,

    [string]$DatabaseName = (
        "materials_restore_" + (Get-Date -Format "yyyyMMdd_HHmmss") + "_" +
        [guid]::NewGuid().ToString("N").Substring(0, 8)
    )
)

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path $PSScriptRoot -Parent
$composeArgs = @("-f", "compose.yaml", "-f", "compose.https.yaml")

function Assert-Command([string]$Message) {
    if ($LASTEXITCODE -ne 0) {
        throw "$Message (codigo $LASTEXITCODE)."
    }
}

if ($DatabaseName -notmatch '^materials_restore_[a-z0-9_]+$' -or
    $DatabaseName.Length -gt 63) {
    throw "Use um nome de ate 63 caracteres iniciado por materials_restore_, com letras minusculas, numeros e sublinhados."
}

$backup = Get-Item -LiteralPath $BackupPath
if ($backup.PSIsContainer -or $backup.Length -eq 0) {
    throw "Informe um arquivo de backup nao vazio."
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

    $remoteFile = "/tmp/restore-" + [guid]::NewGuid().ToString("N") + ".dump"

    try {
        docker cp $backup.FullName "${container}:$remoteFile"
        Assert-Command "Copia do backup para o container falhou"

        $archiveList = docker exec $container pg_restore --list $remoteFile
        Assert-Command "Leitura do backup falhou"
        if (-not $archiveList) {
            throw "Listagem do backup esta vazia."
        }

        docker exec $container createdb -U materials_app --template=template0 $DatabaseName
        Assert-Command "Criacao do banco falhou; um banco existente nao sera substituido"

        docker exec $container pg_restore -U materials_app -d $DatabaseName --exit-on-error --single-transaction --no-owner --no-privileges $remoteFile
        Assert-Command "Restauracao falhou; o banco criado foi mantido para diagnostico"

        docker exec $container psql -U materials_app -d $DatabaseName -v ON_ERROR_STOP=1 -c "SELECT current_database() AS banco, count(*) AS materiais FROM public.materials;"
        Assert-Command "Consulta do banco restaurado falhou"

        Write-Host "Restauracao concluida no banco separado: $DatabaseName"
        Write-Host "O banco materials_return usado pela aplicacao nao foi alterado."
    } finally {
        docker exec $container rm -f $remoteFile | Out-Null
        if ($LASTEXITCODE -ne 0) {
            Write-Warning "Nao foi possivel remover o arquivo temporario do container."
        }
    }
} finally {
    Pop-Location
}
