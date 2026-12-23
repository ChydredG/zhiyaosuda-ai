param(
    [switch]$NoCache
)

$ErrorActionPreference = 'Stop'

$cloudRoot = Split-Path -Parent $PSScriptRoot
$environmentFile = Join-Path $cloudRoot '.env'
$composeFile = Join-Path $cloudRoot 'deploy\docker-compose.yml'
$artifactDirectory = Join-Path $cloudRoot 'deploy\docker\artifacts'
$services = @(
    'medicine-account-service',
    'medicine-catalog-service',
    'medicine-inventory-service',
    'medicine-order-service',
    'medicine-delivery-service',
    'medicine-ai-chat-service',
    'medicine-dashboard-service',
    'medicine-cloud-gateway'
)

if (-not (Test-Path -LiteralPath $environmentFile)) {
    throw "Missing $environmentFile. Copy .env.example to .env first."
}

Push-Location $cloudRoot
try {
    & mvn -DskipTests package
    if ($LASTEXITCODE -ne 0) {
        throw "Maven package failed with exit code $LASTEXITCODE."
    }
} finally {
    Pop-Location
}

New-Item -ItemType Directory -Force -Path $artifactDirectory | Out-Null
foreach ($service in $services) {
    $source = Join-Path $cloudRoot "$service\target\$service-1.0.0-SNAPSHOT-runtime.jar"
    if (-not (Test-Path -LiteralPath $source)) {
        throw "Missing runtime JAR: $source"
    }
    Copy-Item -LiteralPath $source -Destination (Join-Path $artifactDirectory "$service.jar") -Force
}

$arguments = @(
    'compose', '--env-file', $environmentFile,
    '-f', $composeFile, '--profile', 'apps', 'build'
)
if ($NoCache) { $arguments += '--no-cache' }

& docker @arguments
if ($LASTEXITCODE -ne 0) {
    throw "Container image build failed with exit code $LASTEXITCODE."
}

Write-Host 'Built Agent, gateway, and seven business-service images.'

