param(
    [switch]$Build,
    [int]$TimeoutSeconds = 360
)

$ErrorActionPreference = 'Stop'

$cloudRoot = Split-Path -Parent $PSScriptRoot
$environmentFile = Join-Path $cloudRoot '.env'
$composeFile = Join-Path $cloudRoot 'deploy\docker-compose.yml'
$pidFile = Join-Path $cloudRoot 'runtime\service-pids.json'

if (-not (Test-Path -LiteralPath $environmentFile)) {
    throw "Missing $environmentFile. Copy .env.example to .env first."
}

if (Test-Path -LiteralPath $pidFile) {
    $localJavaProcesses = @()
    foreach ($entry in (Get-Content -Raw -LiteralPath $pidFile | ConvertFrom-Json)) {
        $process = Get-Process -Id $entry.pid -ErrorAction SilentlyContinue
        if ($process -and $process.ProcessName -like 'java*') {
            $localJavaProcesses += "$($entry.module) (PID $($entry.pid))"
        }
    }
    if ($localJavaProcesses.Count -gt 0) {
        throw "Local JAR services still occupy the application ports: $($localJavaProcesses -join ', '). Run scripts\stop-services.ps1 first."
    }
}

$baseArguments = @(
    'compose', '--env-file', $environmentFile,
    '-f', $composeFile, '--profile', 'apps'
)

if ($Build) {
    & docker @baseArguments build
    if ($LASTEXITCODE -ne 0) { throw "Container image build failed with exit code $LASTEXITCODE." }
}

$upArguments = $baseArguments + @('up', '-d')
if (-not $Build) { $upArguments += '--no-build' }
& docker @upArguments
if ($LASTEXITCODE -ne 0) { throw "Container startup failed with exit code $LASTEXITCODE." }

$applicationContainers = @(
    'medicine-agent',
    'medicine-account-service',
    'medicine-catalog-service',
    'medicine-inventory-service',
    'medicine-order-service',
    'medicine-delivery-service',
    'medicine-ai-chat-service',
    'medicine-dashboard-service',
    'medicine-cloud-gateway'
)

$deadline = (Get-Date).AddSeconds($TimeoutSeconds)
do {
    $states = @{}
    foreach ($container in $applicationContainers) {
        $state = (& docker inspect --format '{{if .State.Health}}{{.State.Health.Status}}{{else}}{{.State.Status}}{{end}}' $container 2>$null)
        $states[$container] = if ($LASTEXITCODE -eq 0) { "$state".Trim() } else { 'missing' }
    }

    $failed = @($states.GetEnumerator() | Where-Object { $_.Value -in @('unhealthy', 'exited', 'dead') })
    if ($failed.Count -gt 0) {
        $description = ($failed | ForEach-Object { "$($_.Key)=$($_.Value)" }) -join ', '
        throw "A business-service container failed: $description. Inspect it with docker compose logs <service>."
    }

    $pending = @($states.GetEnumerator() | Where-Object { $_.Value -ne 'healthy' })
    if ($pending.Count -eq 0) { break }
    Start-Sleep -Seconds 5
} while ((Get-Date) -lt $deadline)

if ($pending.Count -gt 0) {
    $description = ($pending | ForEach-Object { "$($_.Key)=$($_.Value)" }) -join ', '
    throw "Timed out waiting for container health: $description"
}

& docker @baseArguments ps
Write-Host 'The Python Agent and all eight Java application containers are healthy.'
Write-Host 'Gateway: http://127.0.0.1:9000'

