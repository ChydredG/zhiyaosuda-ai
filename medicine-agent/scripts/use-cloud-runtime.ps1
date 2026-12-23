$projectRoot = Split-Path -Parent $PSScriptRoot
$cloudEnvironmentFile = Join-Path $projectRoot '..\medicine-cloud\.env'

if (-not (Test-Path -LiteralPath $cloudEnvironmentFile)) {
    throw "Missing $cloudEnvironmentFile. Configure medicine-cloud first."
}

$cloudEnvironment = @{}
Get-Content -LiteralPath $cloudEnvironmentFile | ForEach-Object {
    $line = $_.Trim()
    if ($line -and -not $line.StartsWith('#')) {
        $parts = $line.Split('=', 2)
        if ($parts.Count -eq 2) {
            $cloudEnvironment[$parts[0].Trim()] = $parts[1]
        }
    }
}

$internalToken = $cloudEnvironment['MEDICINE_AI_SERVICE_TOKEN']
if (-not $internalToken) {
    throw 'MEDICINE_AI_SERVICE_TOKEN is missing from medicine-cloud/.env.'
}

[Environment]::SetEnvironmentVariable('AI_INTERNAL_TOKEN', $internalToken, 'Process')
[Environment]::SetEnvironmentVariable('JAVA_BACKEND_BASE_URL', 'http://127.0.0.1:9000', 'Process')
