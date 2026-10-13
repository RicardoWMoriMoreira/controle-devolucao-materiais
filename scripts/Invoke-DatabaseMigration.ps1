param(
    [Parameter(Mandatory = $true)]
    [ValidateNotNullOrEmpty()]
    [string]$DatabaseUrl,

    [Parameter(Mandatory = $true)]
    [ValidateNotNullOrEmpty()]
    [string]$DatabaseUsername,

    [Parameter(Mandatory = $true)]
    [ValidateNotNullOrEmpty()]
    [string]$DockerNetwork,

    [ValidateNotNullOrEmpty()]
    [string]$Image = "materials-return-backend:local"
)

$ErrorActionPreference = "Stop"

if ($DatabaseUrl -notmatch '^jdbc:postgresql://') {
    throw "Informe uma URL JDBC PostgreSQL."
}

docker network inspect $DockerNetwork --format '{{.Name}}'
if ($LASTEXITCODE -ne 0) {
    throw "Rede Docker nao encontrada."
}

$senha = Read-Host "Senha do papel de migracoes" -AsSecureString
$senhaAnterior = $env:MIGRATION_DB_PASSWORD

try {
    $env:MIGRATION_DB_PASSWORD = [System.Net.NetworkCredential]::new(
        "", $senha
    ).Password

    docker run --rm --network $DockerNetwork `
        -e "MIGRATION_DB_URL=$DatabaseUrl" `
        -e "MIGRATION_DB_USERNAME=$DatabaseUsername" `
        -e MIGRATION_DB_PASSWORD `
        $Image --migrate

    $codigo = $LASTEXITCODE

    if ($codigo -ne 0) {
        throw "Migracao falhou com codigo $codigo."
    }

    Write-Host "Migracao concluida. Codigo de saida: $codigo"
} finally {
    $env:MIGRATION_DB_PASSWORD = $senhaAnterior
    Remove-Variable senha -ErrorAction SilentlyContinue
}
