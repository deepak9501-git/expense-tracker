# Safe backend startup: stop old instance, then start Spring Boot.
# Loads ../.env if present (copy from ../.env.example for MAIL_* settings).
$ErrorActionPreference = 'Stop'

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$envFile = Join-Path $scriptDir '..\.env'
if (Test-Path $envFile) {
    Write-Host "Loading environment from $envFile"
    Get-Content $envFile | ForEach-Object {
        $line = $_.Trim()
        if ($line -eq '' -or $line.StartsWith('#')) { return }
        $idx = $line.IndexOf('=')
        if ($idx -lt 1) { return }
        $name = $line.Substring(0, $idx).Trim()
        $value = $line.Substring($idx + 1).Trim().Trim('"').Trim("'")
        Set-Item -Path "Env:$name" -Value $value
    }
    if ($env:MAIL_ENABLED -ne 'true') {
        Write-Host 'MAIL_ENABLED is not true — emails will only appear in backend logs as [MAIL-DEMO].' -ForegroundColor Yellow
    }
} else {
    Write-Host 'No .env file — copy expense-tracker\.env.example to .env and set MAIL_* for real email.' -ForegroundColor Yellow
}

Write-Host 'Preparing backend startup...'
powershell -ExecutionPolicy Bypass -File (Join-Path $scriptDir 'stop-backend.ps1')

Write-Host 'Starting backend...'
Set-Location $scriptDir
mvn spring-boot:run
