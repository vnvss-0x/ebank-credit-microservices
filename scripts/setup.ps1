$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $projectRoot '.env'
$template = Get-Content -LiteralPath (Join-Path $projectRoot '.env.example') -Raw

if (!(Test-Path -LiteralPath $envFile)) {
    [IO.File]::WriteAllText($envFile, $template)
}
$settings = Get-Content -LiteralPath $envFile -Raw
$secretNames = @(
    'DB_PASSWORD', 'KEYCLOAK_ADMIN_PASSWORD', 'DEMO_CLIENT_PASSWORD',
    'DEMO_SECOND_CLIENT_PASSWORD', 'DEMO_ADVISOR_PASSWORD', 'TELEGRAM_BOT_CLIENT_SECRET'
)
$generator = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try {
    foreach ($name in $secretNames) {
        $line = '(?m)^' + $name + '=([^\r\n]*)\r?$'
        $match = [regex]::Match($settings, $line)
        if ($match.Success -and $match.Groups[1].Value.Trim().Trim('"', "'")) { continue }

        $bytes = New-Object byte[] 24
        $generator.GetBytes($bytes)
        $password = ($bytes | ForEach-Object { $_.ToString('x2') }) -join ''
        $setting = "$name=$password"
        if ($match.Success) {
            $settings = [regex]::Replace($settings, $line, $setting)
        } else {
            $settings = $settings.TrimEnd() + [Environment]::NewLine + $setting + [Environment]::NewLine
        }
    }
} finally {
    $generator.Dispose()
}
[IO.File]::WriteAllText($envFile, $settings)
Write-Host 'Local credentials are available in .env. Keep this file private.'
