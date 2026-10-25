$ErrorActionPreference = 'Stop'

$cloudRoot = Split-Path -Parent $PSScriptRoot
$platformRoot = Split-Path -Parent $cloudRoot
$runtimeDirectory = Join-Path $cloudRoot 'runtime'
$logDirectory = Join-Path $runtimeDirectory 'logs'
$pidFile = Join-Path $runtimeDirectory 'frontend-pids.json'

if (Test-Path -LiteralPath $pidFile) {
    $recorded = @(Get-Content -LiteralPath $pidFile -Raw | ConvertFrom-Json)
    $live = @($recorded | Where-Object { Get-Process -Id $_.pid -ErrorAction SilentlyContinue })
    if ($live.Count -gt 0) {
        throw "Frontend processes are already running. Stop them with scripts\stop-frontends.ps1 first."
    }
    Remove-Item -LiteralPath $pidFile
}

$frontends = @(
    [PSCustomObject]@{ name = 'medicine-admin-vue3'; port = 8081 },
    [PSCustomObject]@{ name = 'medicine-user-vue3'; port = 8082 },
    [PSCustomObject]@{ name = 'medicine-rider-vue3'; port = 8083 }
)

New-Item -ItemType Directory -Force -Path $logDirectory | Out-Null
$running = @()

foreach ($frontend in $frontends) {
    $workingDirectory = Join-Path $platformRoot $frontend.name
    $cli = Join-Path $workingDirectory 'node_modules\@vue\cli-service\bin\vue-cli-service.js'
    if (-not (Test-Path -LiteralPath $cli)) {
        throw "Missing $cli. Run npm install in $workingDirectory first."
    }

    $stdout = Join-Path $logDirectory "$($frontend.name).out.log"
    $stderr = Join-Path $logDirectory "$($frontend.name).err.log"
    $process = Start-Process -FilePath 'node' `
        -ArgumentList @($cli, 'serve', '--host', '127.0.0.1', '--port', $frontend.port) `
        -WorkingDirectory $workingDirectory -WindowStyle Hidden `
        -RedirectStandardOutput $stdout -RedirectStandardError $stderr -PassThru
    $running += [PSCustomObject]@{
        name = $frontend.name
        port = $frontend.port
        pid = $process.Id
    }
}

$running | ConvertTo-Json | Set-Content -LiteralPath $pidFile -Encoding UTF8
Write-Host "Started $($running.Count) frontend processes. PID file: $pidFile"
foreach ($frontend in $running) {
    Write-Host "$($frontend.name): http://127.0.0.1:$($frontend.port)"
}
