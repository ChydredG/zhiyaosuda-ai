$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $PSScriptRoot
. (Join-Path $PSScriptRoot 'use-cloud-runtime.ps1')

if (-not (Get-Command conda -ErrorAction SilentlyContinue)) {
    throw 'Conda was not found. Initialize Anaconda or Miniconda first.'
}

Push-Location $projectRoot
try {
    conda run --no-capture-output -n medicine python -m uvicorn app.main:app --host 127.0.0.1 --port 8090 --reload
} finally {
    Pop-Location
}
