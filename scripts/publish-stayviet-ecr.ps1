[CmdletBinding()]
param(
    [switch]$CheckLocal,
    [string]$ExpectedAccount,
    [string]$Profile,
    [switch]$PromptForLabSession,
    [string]$Tag,
    [switch]$Push
)
$ErrorActionPreference = 'Stop'
$command = @('-3.14', (Join-Path $PSScriptRoot 'publish_stayviet_ecr.py'))
if ($CheckLocal) { $command += '--check-local' }
if ($ExpectedAccount) { $command += @('--expected-account', $ExpectedAccount) }
if ($Profile) { $command += @('--profile', $Profile) }
if ($PromptForLabSession) { $command += '--prompt-lab-session' }
if ($Tag) { $command += @('--tag', $Tag) }
if ($Push) { $command += '--push' }
& py.exe @command
exit $LASTEXITCODE
