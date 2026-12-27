param([switch]$IncludeInfrastructure)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$runPath = Join-Path $root '.run-local'
$services = @(
    'telegram-bot-service', 'audit-service', 'notification-service', 'credit-service',
    'account-service', 'customer-service', 'gateway-service', 'config-service', 'discovery-service'
)
foreach ($name in $services) {
    $stateFile = Join-Path $runPath "$name.json"
    if (!(Test-Path -LiteralPath $stateFile)) { continue }

    $state = Get-Content -LiteralPath $stateFile -Raw | ConvertFrom-Json
    $process = Get-Process -Id $state.processId -ErrorAction SilentlyContinue
    if ($process -and ([string]$process.StartTime.ToUniversalTime().Ticks -eq $state.started)) {
        Stop-Process -InputObject $process
        Write-Host "$name stopped."
    }
    Remove-Item -LiteralPath $stateFile
}

if ($IncludeInfrastructure) {
    Push-Location $root
    try {
        docker compose stop
        if ($LASTEXITCODE -ne 0) { throw 'Docker Compose could not stop the infrastructure.' }
    } finally {
        Pop-Location
    }
}
