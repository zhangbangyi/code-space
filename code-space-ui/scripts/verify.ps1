<#
.SYNOPSIS
    一键执行前端全部校验：格式 → Lint → 类型 → 单元测试 → 构建。

.DESCRIPTION
    与 CI 使用同一套命令，保证"本地能过、CI 也能过"。
    任何一步失败即立即停止，并以非 0 退出码结束，便于接入任意 CI 平台。

    实现说明：
    - 不设置 $ErrorActionPreference = 'Stop'。PowerShell 会把原生命令写到 stderr
      的内容当作 NativeCommandError 抛出，从而掩盖真实退出码；这里统一看 $LASTEXITCODE。
    - 不通过变量 + splat 调用 npm。npm 在 Windows 上是 .cmd shim，
      用 `& $exe @args` 传参会导致 npm 解析不出脚本名；按名字显式调用才稳定。

.EXAMPLE
    .\scripts\verify.ps1
    .\scripts\verify.ps1 -SkipBuild     # 日常开发时跳过构建
#>
[CmdletBinding()]
param(
    [switch]$SkipFormat,
    [switch]$SkipLint,
    [switch]$SkipTypeCheck,
    [switch]$SkipTest,
    [switch]$SkipBuild
)

$projectRoot = Split-Path -Parent $PSScriptRoot
Set-Location $projectRoot

$steps = @(
    @{ Name = '格式检查'; Skip = [bool]$SkipFormat;    Flag = 'format' },
    @{ Name = 'ESLint';   Skip = [bool]$SkipLint;      Flag = 'lint' },
    @{ Name = '类型检查'; Skip = [bool]$SkipTypeCheck; Flag = 'typecheck' },
    @{ Name = '单元测试'; Skip = [bool]$SkipTest;      Flag = 'test' },
    @{ Name = '生产构建'; Skip = [bool]$SkipBuild;     Flag = 'build' }
)

function Invoke-Step {
    param([string]$Flag)

    switch ($Flag) {
        'format'    { npm run format:check }
        'lint'      { npm run lint }
        'typecheck' { npm run type-check }
        'test'      { npm run test:unit -- --run }
        'build'     { npm run build }
        default     { throw "未知步骤：$Flag" }
    }
}

$failed = @()
$index = 0
$total = ($steps | Where-Object { -not $_.Skip }).Count

foreach ($step in $steps) {
    if ($step.Skip) {
        Write-Host "[跳过] $($step.Name)" -ForegroundColor DarkGray
        continue
    }

    $index++
    Write-Host ''
    Write-Host "==> [$index/$total] $($step.Name)" -ForegroundColor Cyan

    Invoke-Step -Flag $step.Flag

    if ($LASTEXITCODE -ne 0) {
        Write-Host "  [失败] $($step.Name)（退出码 $LASTEXITCODE）" -ForegroundColor Red
        $failed += $step.Name
        break
    }
    Write-Host "  [通过] $($step.Name)" -ForegroundColor Green
}

Write-Host ''
if ($failed.Count -gt 0) {
    Write-Host "校验未通过：$($failed -join '、')" -ForegroundColor Red
    exit 1
}

Write-Host '全部校验通过' -ForegroundColor Green
exit 0
