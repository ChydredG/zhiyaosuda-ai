[CmdletBinding()]
param(
    [string]$DbHost = "127.0.0.1",
    [int]$DbPort = 3306,
    [string]$DbUser = "root",
    [string]$DbPassword = $env:MEDICINE_MYSQL_PASSWORD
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
$migrations = @(
    @{ File = "V005__add_ai_message_request_id.sql"; Marker = "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='zysd' AND table_name='ai_message' AND column_name='request_id';" },
    @{ File = "V006__add_rider_delivery.sql"; Marker = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='zysd' AND table_name='rider';" },
    @{ File = "V007__add_mock_payment_and_refund.sql"; Marker = "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='zysd' AND table_name='orders' AND column_name='pay_status';" },
    @{ File = "V008__harden_delivery_and_inventory.sql"; Marker = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='zysd' AND table_name='inventory_change';" },
    @{ File = "V009__support_manual_inventory_and_order_cancellation.sql"; Marker = "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='zysd' AND table_name='inventory_change' AND column_name='operator_type';" }
)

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
    $baseTableCount = & $mysqlCommand.Source @mysqlArguments --execute="SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='zysd' AND table_name IN ('user_account','orders','ai_message');"
    if ($LASTEXITCODE -ne 0) {
        throw "无法连接 MySQL，请检查地址、端口、账号和密码。"
    }
    if ([int]$baseTableCount -ne 3) {
        throw "数据库缺少 V001～V004 的基础表，请对全新库使用 initialize-database.ps1。"
    }

    foreach ($migration in $migrations) {
        $markerQuery = [string]$migration.Marker
        $migrationFile = [string]$migration.File
        $applied = & $mysqlCommand.Source @mysqlArguments "--execute=$markerQuery"
        if ($LASTEXITCODE -ne 0) {
            throw "无法检查数据库迁移状态：$migrationFile"
        }
        if ([int]$applied -gt 0) {
            Write-Host "已跳过：$migrationFile"
            continue
        }

        $scriptPath = Join-Path $migrationRoot $migrationFile
        if (-not (Test-Path -LiteralPath $scriptPath -PathType Leaf)) {
            throw "数据库脚本不存在：$scriptPath"
        }
        Write-Host "正在执行：$migrationFile"
        Get-Content -LiteralPath $scriptPath -Raw -Encoding UTF8 | & $mysqlCommand.Source @mysqlArguments
        if ($LASTEXITCODE -ne 0) {
            throw "数据库脚本执行失败：$scriptPath"
        }
    }

    Write-Host "数据库 zysd 已升级到 V009。"
}
finally {
    $env:MYSQL_PWD = $previousMysqlPassword
}
