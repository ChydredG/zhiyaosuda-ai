$ErrorActionPreference = 'Stop'

$cloudRoot = Split-Path -Parent $PSScriptRoot
Push-Location $cloudRoot
try {
    mvn clean package
} finally {
    Pop-Location
}
