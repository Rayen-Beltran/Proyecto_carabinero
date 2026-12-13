$ErrorActionPreference = "Stop"

Set-Location $PSScriptRoot

$env:DB_URL = "jdbc:postgresql://ep-damp-smoke-bdnt2ohc-pooler.c-8.us-east-2.aws.neon.tech:5432/neondb?sslmode=require&channelBinding=require"

$env:DB_USERNAME = "neondb_owner"

$env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host "Contraseña de Neon" -AsSecureString)).Password

$env:SEED_ENABLED = "false"

if (-not $env:JWT_SECRET) {
    $bytes = New-Object byte[] 32
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    $rng.GetBytes($bytes)
    $rng.Dispose()

    $env:JWT_SECRET = [Convert]::ToBase64String($bytes)
}

Write-Host "Variables configuradas correctamente" -ForegroundColor Green
Write-Host "Iniciando usuarios-service..." -ForegroundColor Cyan

.\mvnw.cmd spring-boot:run