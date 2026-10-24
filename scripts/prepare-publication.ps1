[CmdletBinding()]
param([switch]$Commit)

$ErrorActionPreference = 'Stop'
$repo = Split-Path -Parent $PSScriptRoot
$blocked = '(?i)(senha\s*=|password\s*=|secret\s*=|token\s*=|cpf\s*[:=]|C:\\Users\\eduso)'
$hits = Get-ChildItem -LiteralPath $repo -Recurse -File |
    Where-Object { $_.FullName -notmatch '\\(\.git|build|\.tools)\\' } |
    Select-String -Pattern $blocked
if ($hits) {
    $hits | Format-Table Path,LineNumber,Line -AutoSize
    throw 'Publication blocked: review sensitive or machine-specific content.'
}

& (Join-Path $PSScriptRoot 'test.ps1')
if ($Commit) {
    if (-not (Test-Path -LiteralPath (Join-Path $repo '.git'))) {
        git -C $repo init -b main
    }
    git -C $repo add .
    git -C $repo diff --cached --check
    if ($LASTEXITCODE -ne 0) { throw 'Git whitespace validation failed.' }
    git -C $repo commit -m 'feat: add concurrency and TCP reliability lab'
    if ($LASTEXITCODE -ne 0) { throw 'Git commit failed.' }
}
