$ErrorActionPreference = 'Stop'

$cloudRoot = Split-Path -Parent $PSScriptRoot
$pidFile = Join-Path $cloudRoot 'runtime\frontend-pids.json'

if (-not (Test-Path -LiteralPath $pidFile)) {
    Write-Host 'PID file not found. No recorded frontends to stop.'
    exit 0
}

$frontends = @(Get-Content -LiteralPath $pidFile -Raw | ConvertFrom-Json)
foreach ($frontend in $frontends) {
    $process = Get-Process -Id $frontend.pid -ErrorAction SilentlyContinue
    if ($null -ne $process) {
        Stop-Process -Id $frontend.pid
        Write-Host "Stopped $($frontend.name) (PID $($frontend.pid))"
    }
}

Remove-Item -LiteralPath $pidFile
