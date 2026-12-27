param([switch]$SkipBuild, [switch]$SkipInfrastructure)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$runPath = Join-Path $root '.run-local'
$javaName = if ($env:OS -eq 'Windows_NT') { 'java.exe' } else { 'java' }
$java = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME "bin/$javaName" } else { (Get-Command java).Source }
$services = [ordered]@{
    'discovery-service' = 'http://127.0.0.1:19061/eureka/apps'
    'config-service' = 'http://127.0.0.1:19088/credit-service/default'
    'gateway-service' = 'http://127.0.0.1:19080/actuator/health'
    'customer-service' = 'http://127.0.0.1:19081/actuator/health'
    'account-service' = 'http://127.0.0.1:19082/actuator/health'
    'credit-service' = 'http://127.0.0.1:19083/actuator/health'
    'notification-service' = 'http://127.0.0.1:19084/actuator/health'
    'audit-service' = 'http://127.0.0.1:19085/actuator/health'
    'telegram-bot-service' = 'http://127.0.0.1:19086/actuator/health'
}

function Start-EbankService($Name, $HealthUrl, $Settings) {
    $stateFile = Join-Path $runPath "$Name.json"
    if (Test-Path -LiteralPath $stateFile) {
        $previous = Get-Content -LiteralPath $stateFile -Raw | ConvertFrom-Json
        $existing = Get-Process -Id $previous.processId -ErrorAction SilentlyContinue
        if ($existing -and ([string]$existing.StartTime.ToUniversalTime().Ticks -eq $previous.started)) {
            throw "$Name is already running. Use scripts/stop.ps1 before restarting."
        }
    }

    $jar = Get-Item -LiteralPath (Join-Path $root "$Name/target/$Name-1.0.0.jar")
    $processOptions = @{
        FilePath = $java
        ArgumentList = ('-Xms48m -Xmx256m -jar "{0}"' -f $jar.FullName)
        WorkingDirectory = $root
        RedirectStandardOutput = (Join-Path $runPath "$Name.log")
        RedirectStandardError = (Join-Path $runPath "$Name.err.log")
        PassThru = $true
    }
    if ($env:OS -eq 'Windows_NT') { $processOptions.WindowStyle = 'Hidden' }

    $previousEnv = @{}
    try {
        foreach ($entry in $Settings.GetEnumerator()) {
            $previousEnv[$entry.Key] = [Environment]::GetEnvironmentVariable($entry.Key, 'Process')
            [Environment]::SetEnvironmentVariable($entry.Key, $entry.Value, 'Process')
        }
        $process = Start-Process @processOptions
    } finally {
        foreach ($entry in $previousEnv.GetEnumerator()) {
            [Environment]::SetEnvironmentVariable($entry.Key, $entry.Value, 'Process')
        }
    }

    @{ processId = $process.Id; started = [string]$process.StartTime.ToUniversalTime().Ticks } |
        ConvertTo-Json | Set-Content -LiteralPath $stateFile

    $deadline = [DateTime]::UtcNow.AddSeconds(120)
    while ([DateTime]::UtcNow -lt $deadline) {
        if ($process.HasExited) { break }
        try {
            Invoke-WebRequest -UseBasicParsing -Uri $HealthUrl -TimeoutSec 3 | Out-Null
            Write-Host "$Name is ready."
            return
        } catch {
            Start-Sleep -Seconds 2
        }
    }
    throw "$Name did not become ready. Check .run-local/$Name.log and .run-local/$Name.err.log."
}

Push-Location $root
try {
    & (Join-Path $PSScriptRoot 'setup.ps1')
    if (!$SkipInfrastructure) {
        docker compose up -d --wait
        if ($LASTEXITCODE -ne 0) { throw 'Docker Compose could not start the infrastructure.' }
    }
    if (!$SkipBuild) {
        mvn -B -ntp -DskipTests package
        if ($LASTEXITCODE -ne 0) { throw 'Maven packaging failed.' }
    }

    $localSettings = @{}
    foreach ($line in Get-Content -LiteralPath (Join-Path $root '.env')) {
        if ($line -match '^([A-Z][A-Z0-9_]*)=(.*)$') {
            $localSettings[$Matches[1]] = $Matches[2].Trim().Trim('"', "'")
        }
    }
    [IO.Directory]::CreateDirectory($runPath) | Out-Null
    foreach ($name in $services.Keys) {
        $settings = @{}
        if ($name -notin @('discovery-service', 'config-service', 'gateway-service')) {
            foreach ($key in $localSettings.Keys) {
                if ($key -like 'DB_*' -or $key -like '*_DB_URL' -or $key -like 'DEMO_*_USERNAME' -or
                    $key -eq 'TELEGRAM_BOT_USERNAME' -or
                    ($name -eq 'telegram-bot-service' -and ($key -like 'GROQ_*' -or $key -like 'TELEGRAM_*'))) {
                    $settings[$key] = $localSettings[$key]
                }
            }
        }
        Start-EbankService $name $services[$name] $settings
    }
    Write-Host 'Backend ready. Run npm start from front-end to open the web application.'
} finally {
    Pop-Location
}
