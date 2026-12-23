param(
    [switch]$Mock
)

$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $PSScriptRoot
$runtimeDirectory = Join-Path $projectRoot 'runtime'
$logDirectory = Join-Path $runtimeDirectory 'logs'
$pidFile = Join-Path $runtimeDirectory 'agent-pid.json'

. (Join-Path $PSScriptRoot 'use-cloud-runtime.ps1')

if ($Mock) {
    [Environment]::SetEnvironmentVariable('AI_MODE', 'mock', 'Process')
}

if (-not (Get-Command conda -ErrorAction SilentlyContinue)) {
    throw 'Conda was not found. Initialize Anaconda or Miniconda first.'
}

if (Test-Path -LiteralPath $pidFile) {
    $recorded = Get-Content -LiteralPath $pidFile -Raw | ConvertFrom-Json
    if (Get-Process -Id $recorded.pid -ErrorAction SilentlyContinue) {
        throw "Agent is already running with PID $($recorded.pid)."
    }
    Remove-Item -LiteralPath $pidFile
}

$pythonOutput = @(conda run -n medicine python -c "import sys; print(sys.executable)")
$python = ($pythonOutput | Where-Object { $_.Trim() } | Select-Object -Last 1).Trim()
if (-not (Test-Path -LiteralPath $python)) {
    throw "Unable to resolve the medicine Conda Python executable: $python"
}

New-Item -ItemType Directory -Force -Path $logDirectory | Out-Null
$stdout = Join-Path $logDirectory 'medicine-agent.out.log'
$stderr = Join-Path $logDirectory 'medicine-agent.err.log'
$process = Start-Process -FilePath $python `
    -ArgumentList @('-m', 'uvicorn', 'app.main:app', '--host', '127.0.0.1', '--port', '8090') `
    -WorkingDirectory $projectRoot -WindowStyle Hidden `
    -RedirectStandardOutput $stdout -RedirectStandardError $stderr -PassThru

[PSCustomObject]@{
    name = 'medicine-agent'
    port = 8090
    pid = $process.Id
    mode = if ($Mock) { 'mock' } else { 'configured' }
} | ConvertTo-Json | Set-Content -LiteralPath $pidFile -Encoding UTF8

Write-Host "Started medicine-agent on http://127.0.0.1:8090 (PID $($process.Id))."
Write-Host "PID file: $pidFile"
