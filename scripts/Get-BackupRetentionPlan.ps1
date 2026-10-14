param(
    [string]$BackupDirectory = (
        Join-Path $env:LOCALAPPDATA "MaterialsReturn\backups\personal"
    ),

    [ValidateRange(1, 3650)]
    [int]$RetentionDays = 30,

    [ValidateRange(1, 10000)]
    [int]$MinimumBackups = 10
)

$ErrorActionPreference = "Stop"

if (-not (Test-Path -LiteralPath $BackupDirectory -PathType Container)) {
    throw "Pasta de backups nao encontrada."
}

$limite = (Get-Date).AddDays(-$RetentionDays)

$arquivos = @(
    Get-ChildItem -LiteralPath $BackupDirectory -File |
        Where-Object {
            $_.Name -match '^materials-return-\d{8}-\d{6}-[a-f0-9]{8}\.dump$'
        } |
        Sort-Object LastWriteTime -Descending
)

for ($indice = 0; $indice -lt $arquivos.Count; $indice++) {
    $arquivo = $arquivos[$indice]
    $entreMaisRecentes = $indice -lt $MinimumBackups
    $dentroDoPrazo = $arquivo.LastWriteTime -ge $limite

    $acao = "Manter"
    $motivo = "Dentro do prazo de retencao."

    if ($entreMaisRecentes) {
        $motivo = "Entre os $MinimumBackups backups mais recentes."
    } elseif (-not $dentroDoPrazo) {
        $acao = "Candidato a remocao"
        $motivo = "Fora do prazo e do minimo de backups preservados."
    }

    [pscustomobject]@{
        Name = $arquivo.Name
        LastWriteTime = $arquivo.LastWriteTime
        Length = $arquivo.Length
        Action = $acao
        Reason = $motivo
        FullName = $arquivo.FullName
    }
}
