param(
    [switch]$Remove
)

$ErrorActionPreference = 'Stop'

$cloudRoot = Split-Path -Parent $PSScriptRoot
$environmentFile = Join-Path $cloudRoot '.env'
$composeFile = Join-Path $cloudRoot 'deploy\docker-compose.yml'
$services = @(
    'medicine-cloud-gateway',
    'medicine-dashboard-service',
    'medicine-ai-chat-service',
    'medicine-agent',
    'medicine-delivery-service',
    'medicine-order-service',
    'medicine-inventory-service',
    'medicine-catalog-service',
    'medicine-account-service'
)
$baseArguments = @(
    'compose', '--env-file', $environmentFile,
    '-f', $composeFile, '--profile', 'apps'
)

& docker @($baseArguments + @('stop') + $services)
if ($LASTEXITCODE -ne 0) { throw "Stopping business-service containers failed with exit code $LASTEXITCODE." }

if ($Remove) {
    & docker @($baseArguments + @('rm', '-f') + $services)
    if ($LASTEXITCODE -ne 0) { throw "Removing business-service containers failed with exit code $LASTEXITCODE." }
}

Write-Host 'Business-service containers stopped. Infrastructure containers and data volumes were preserved.'

