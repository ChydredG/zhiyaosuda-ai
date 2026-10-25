$ErrorActionPreference = 'Stop'

$cloudRoot = Split-Path -Parent $PSScriptRoot
$environmentFile = Join-Path $cloudRoot '.env'
$runtimeDirectory = Join-Path $cloudRoot 'runtime'
$logDirectory = Join-Path $runtimeDirectory 'logs'
$pidFile = Join-Path $runtimeDirectory 'service-pids.json'

if (-not (Test-Path -LiteralPath $environmentFile)) {
    throw "Missing $environmentFile. Copy .env.example to .env first."
}

Get-Content -LiteralPath $environmentFile | ForEach-Object {
    $line = $_.Trim()
    if ($line -and -not $line.StartsWith('#')) {
        $parts = $line.Split('=', 2)
        if ($parts.Count -eq 2) {
            [Environment]::SetEnvironmentVariable($parts[0].Trim(), $parts[1], 'Process')
        }
    }
}

New-Item -ItemType Directory -Force -Path $logDirectory | Out-Null

$modules = @(
    'medicine-account-service',
    'medicine-catalog-service',
    'medicine-inventory-service',
    'medicine-order-service',
    'medicine-delivery-service',
    'medicine-ai-chat-service',
    'medicine-dashboard-service',
    'medicine-cloud-gateway'
)

$jars = @{}
foreach ($module in $modules) {
    $jar = Join-Path $cloudRoot "$module\target\$module-1.0.0-SNAPSHOT-runtime.jar"
    if (-not (Test-Path -LiteralPath $jar)) {
        throw "Missing $jar. Run scripts\build.ps1 first."
    }
    $jars[$module] = $jar
}

$running = @()
foreach ($module in $modules) {
    $jar = $jars[$module]
    $stdout = Join-Path $logDirectory "$module.out.log"
    $stderr = Join-Path $logDirectory "$module.err.log"
    $process = Start-Process -FilePath 'java' -ArgumentList @('-jar', $jar) -WorkingDirectory $cloudRoot `
        -WindowStyle Hidden -RedirectStandardOutput $stdout -RedirectStandardError $stderr -PassThru
    $running += [PSCustomObject]@{ module = $module; pid = $process.Id }
    Start-Sleep -Milliseconds 600
}

$running | ConvertTo-Json | Set-Content -LiteralPath $pidFile -Encoding UTF8
Write-Host "Started $($running.Count) service processes. PID file: $pidFile"
Write-Host 'Gateway: http://127.0.0.1:9000'
