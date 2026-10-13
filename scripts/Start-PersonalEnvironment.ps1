$ErrorActionPreference = "Stop"
$projectRoot = Split-Path $PSScriptRoot -Parent

$valoresAnteriores = @{
    PERSONAL_ADMIN_PASSWORD = $env:PERSONAL_ADMIN_PASSWORD
    PERSONAL_RUNTIME_PASSWORD = $env:PERSONAL_RUNTIME_PASSWORD
}

Push-Location $projectRoot
try {
    foreach ($nome in @(
        "PERSONAL_ADMIN_PASSWORD",
        "PERSONAL_RUNTIME_PASSWORD"
    )) {
        $valorAtual = [System.Environment]::GetEnvironmentVariable(
            $nome, "Process"
        )

        if ([string]::IsNullOrWhiteSpace($valorAtual)) {
            $senha = Read-Host "Informe a senha existente de $nome" -AsSecureString
            try {
                $valor = [System.Net.NetworkCredential]::new("", $senha).Password

                if ([string]::IsNullOrWhiteSpace($valor)) {
                    throw "A senha nao pode ser vazia."
                }

                [System.Environment]::SetEnvironmentVariable(
                    $nome, $valor, "Process"
                )
            } finally {
                Remove-Variable senha, valor -ErrorAction SilentlyContinue
            }
        }
    }

    docker compose -f compose.personal.yaml config --quiet
    if ($LASTEXITCODE -ne 0) {
        throw "Configuracao do Compose invalida."
    }

    docker compose -f compose.personal.yaml up -d --wait --wait-timeout 90
    if ($LASTEXITCODE -ne 0) {
        throw "Inicializacao do ambiente pessoal falhou."
    }

    docker compose -f compose.personal.yaml ps
    if ($LASTEXITCODE -ne 0) {
        throw "Consulta dos servicos falhou."
    }

    Write-Host "Acesse https://localhost:8443"
} finally {
    foreach ($nome in $valoresAnteriores.Keys) {
        [System.Environment]::SetEnvironmentVariable(
            $nome, $valoresAnteriores[$nome], "Process"
        )
    }

    Pop-Location
}
