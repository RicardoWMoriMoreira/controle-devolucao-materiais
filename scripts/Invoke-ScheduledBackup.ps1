$ErrorActionPreference = "Stop"
$codigoSaida = 1
$transcricaoIniciada = $false

try {
    $pastaLogs = Join-Path $env:LOCALAPPDATA "MaterialsReturn\logs"
    New-Item -ItemType Directory -Path $pastaLogs -Force | Out-Null

    $id = (Get-Date -Format "yyyyMMdd-HHmmss") + "-" +
        [guid]::NewGuid().ToString("N").Substring(0, 8)
    $arquivoLog = Join-Path $pastaLogs "scheduled-backup-$id.log"

    Start-Transcript -LiteralPath $arquivoLog | Out-Null
    $transcricaoIniciada = $true

    Write-Host "Inicio do backup agendado: $(Get-Date -Format o)"

    & (Join-Path $PSScriptRoot "Backup-Database.ps1")

    Write-Host "Backup agendado concluido com sucesso."
    $codigoSaida = 0
} catch {
    Write-Error -Message (
        "Backup agendado falhou: " + $_.Exception.Message
    ) -ErrorAction Continue
} finally {
    if ($transcricaoIniciada) {
        Stop-Transcript | Out-Null
    }
}

exit $codigoSaida
