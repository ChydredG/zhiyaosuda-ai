$ErrorActionPreference = 'Stop'

$cloudRoot = Split-Path -Parent $PSScriptRoot
$environmentFile = Join-Path $cloudRoot '.env'
$composeFile = Join-Path $cloudRoot 'deploy\docker-compose.yml'

if (-not (Test-Path -LiteralPath $environmentFile)) {
    throw "缺少 $environmentFile，请先复制 .env.example 为 .env 并检查密码。"
}

docker compose --env-file $environmentFile -f $composeFile up -d
docker compose --env-file $environmentFile -f $composeFile ps
