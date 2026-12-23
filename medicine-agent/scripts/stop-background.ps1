$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $PSScriptRoot
$pidFile = Join-Path $projectRoot 'runtime\agent-pid.json'

if (-not (Test-Path -LiteralPath $pidFile)) {
    Write-Host 'PID file not found. No recorded Agent process to stop.'
    exit 0
}

$agent = Get-Content -LiteralPath $pidFile -Raw | ConvertFrom-Json
$process = Get-Process -Id $agent.pid -ErrorAction SilentlyContinue
if ($null -ne $process) {
    Stop-Process -Id $agent.pid
    Write-Host "Stopped medicine-agent (PID $($agent.pid))."
}

Remove-Item -LiteralPath $pidFile
