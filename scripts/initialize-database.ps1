[CmdletBinding()]
param(
    [string]$DbHost = "127.0.0.1",
    [int]$DbPort = 3306,
    [string]$DbUser = "root",
    [string]$DbPassword = $env:MEDICINE_MYSQL_PASSWORD,
    [switch]$IncludeSeed,
    [switch]$IncludeExtendedSeed
)

$ErrorActionPreference = "Stop"

$mysqlCommand = Get-Command mysql -ErrorAction SilentlyContinue
if ($null -eq $mysqlCommand) {
    throw "未找到 mysql 命令，请先将 MySQL bin 目录加入 PATH。"
}

if ([string]::IsNullOrWhiteSpace($DbPassword)) {
    $securePassword = Read-Host "请输入 MySQL 密码" -AsSecureString
    $passwordPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePassword)
    try {
        $DbPassword = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($passwordPointer)
    }
    finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($passwordPointer)
    }
}

$workspaceRoot = Split-Path -Parent $PSScriptRoot
$migrationRoot = Join-Path $workspaceRoot "medicine-server\src\main\resources\sql\migration"
$seedRoot = Join-Path $workspaceRoot "medicine-server\src\main\resources\sql\seed"
$scripts = @(
    (Join-Path $migrationRoot "V001__init_zysd_schema.sql"),
    (Join-Path $migrationRoot "V002__simplify_to_13_tables.sql"),
    (Join-Path $migrationRoot "V003__store_drug_images_in_database.sql"),
    (Join-Path $migrationRoot "V004__initialize_admin_account.sql"),
    (Join-Path $migrationRoot "V005__add_ai_message_request_id.sql"),
    (Join-Path $migrationRoot "V006__add_rider_delivery.sql"),
    (Join-Path $migrationRoot "V007__add_mock_payment_and_refund.sql"),
    (Join-Path $migrationRoot "V008__harden_delivery_and_inventory.sql"),
    (Join-Path $migrationRoot "V009__support_manual_inventory_and_order_cancellation.sql")
)
if ($IncludeSeed) {
    $scripts += Join-Path $seedRoot "S001__seed_verified_otc_catalog.sql"
}
if ($IncludeExtendedSeed) {
    $scripts += Join-Path $seedRoot "S002__seed_extended_otc_catalog.sql"
}

foreach ($scriptPath in $scripts) {
    if (-not (Test-Path -LiteralPath $scriptPath -PathType Leaf)) {
        throw "数据库脚本不存在：$scriptPath"
    }
}

$mysqlArguments = @(
    "--host=$DbHost",
    "--port=$DbPort",
    "--user=$DbUser",
    "--default-character-set=utf8mb4",
    "--batch",
    "--skip-column-names"
)
$previousMysqlPassword = $env:MYSQL_PWD
$env:MYSQL_PWD = $DbPassword

try {
    $tableCount = & $mysqlCommand.Source @mysqlArguments --execute="SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'zysd';"
    if ($LASTEXITCODE -ne 0) {
        throw "无法连接 MySQL，请检查地址、端口、账号和密码。"
    }
    if ([int]$tableCount -gt 0) {
        throw "数据库 zysd 已包含数据表。为避免重复执行一次性迁移，本脚本只初始化全新数据库。"
    }

    foreach ($scriptPath in $scripts) {
        Write-Host "正在执行：$(Split-Path -Leaf $scriptPath)"
        Get-Content -LiteralPath $scriptPath -Raw -Encoding UTF8 | & $mysqlCommand.Source @mysqlArguments
        if ($LASTEXITCODE -ne 0) {
            throw "数据库脚本执行失败：$scriptPath"
        }
    }

    $coreTableCount = & $mysqlCommand.Source @mysqlArguments --execute="SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'zysd';"
    if ($LASTEXITCODE -ne 0 -or [int]$coreTableCount -ne 16) {
        throw "初始化后的表数量不是预期的 16 张，请检查迁移输出。"
    }
    Write-Host "数据库 zysd 初始化完成，共 16 张核心表。"
}
finally {
    $env:MYSQL_PWD = $previousMysqlPassword
}
