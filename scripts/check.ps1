# Logic tests (Checks, RegionalChecks; download fresh Telegram pages) and translation checks.
$ErrorActionPreference='Stop';. "$PSScriptRoot\env.ps1"
& "$Root\tests\run.ps1" -JavaHome $Jdk | Select-Object -Last 2
& "$Root\tests\Localization.ps1"
