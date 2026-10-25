$ErrorActionPreference = 'Stop'

$cloudRoot = Split-Path -Parent $PSScriptRoot
$pidFile = Join-Path $cloudRoot 'runtime\service-pids.json'
if (-not (Test-Path -LiteralPath $pidFile)) {
    Write-Host 'PID file not found. No recorded services to stop.'
    exit 0
}

$services = Get-Content -LiteralPath $pidFile -Raw | ConvertFrom-Json
foreach ($service in $services) {
    $process = Get-Process -Id $service.pid -ErrorAction SilentlyContinue
    if ($null -ne $process) {
        Stop-Process -Id $service.pid
        Write-Host "Stopped $($service.module) (PID $($service.pid))"
    }
}

Remove-Item -LiteralPath $pidFile
