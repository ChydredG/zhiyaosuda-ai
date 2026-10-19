[CmdletBinding()]
param(
    [string]$BackendBaseUrl = "http://127.0.0.1:8080",
    [string]$UserToken,
    [string]$AdminToken,
    [string]$RiderToken
)

$ErrorActionPreference = "Stop"

function Invoke-Check {
    param([string]$Name, [string]$Path, [string]$Token)
    $headers = @{}
    if (-not [string]::IsNullOrWhiteSpace($Token)) {
        $headers.Authorization = $Token
    }
    $response = Invoke-RestMethod -Method Get -Uri "$BackendBaseUrl$Path" -Headers $headers
    if ($null -eq $response -or $response.code -ne 1) {
        throw "冒烟检查失败：$Name ($Path)"
    }
    Write-Host "通过：$Name"
}

Invoke-Check -Name "服务健康" -Path "/api/common/health"
Invoke-Check -Name "药品目录" -Path "/api/user/drugs?current=1&size=1"
if ($UserToken) { Invoke-Check -Name "用户订单" -Path "/api/user/orders/page?current=1&size=1" -Token $UserToken }
if ($AdminToken) { Invoke-Check -Name "管理端订单" -Path "/api/admin/orders/page?current=1&size=1" -Token $AdminToken }
if ($RiderToken) { Invoke-Check -Name "骑手任务" -Path "/api/rider/deliveries?current=1&size=1" -Token $RiderToken }

Write-Host "后端核心链路冒烟检查完成。"
