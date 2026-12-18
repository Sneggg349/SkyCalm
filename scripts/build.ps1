# Clean build of a signed APK. Default output: build\SkyCalm.apk
param([string]$Output)
$ErrorActionPreference='Stop';. "$PSScriptRoot\env.ps1"
if(!(Test-Path $KeyStore)){throw "Signing key missing: $KeyStore. Never create a new one: the phone will refuse the update."}
Remove-Item -Recurse -Force "$Root\build" -ErrorAction SilentlyContinue
if(!$Output){$Output="$Root\build\SkyCalm.apk"}
& "$Root\build.ps1" -JavaHome $Jdk -AndroidSdk $Sdk -KeyStore $KeyStore -Output $Output | Select-Object -Last 1
