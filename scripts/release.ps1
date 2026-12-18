# Full release: checks, build, signature and version check, SHA-256. Usage: scripts\release.ps1 -Version 4.0
# Bump versionCode/versionName in app\src\main\AndroidManifest.xml and app\build.gradle first, write docs\changelog\CHANGELOG-<v>.md.
param([Parameter(Mandatory)][string]$Version)
$ErrorActionPreference='Stop';. "$PSScriptRoot\env.ps1"
$manifest=Get-Content "$Root\app\src\main\AndroidManifest.xml" -Raw
if($manifest -notmatch "android:versionName=`"$([regex]::Escape($Version))`""){throw "AndroidManifest.xml versionName is not $Version"}
& "$PSScriptRoot\check.ps1"
New-Item -ItemType Directory -Force "$Root\outputs" | Out-Null
$apk="$Root\outputs\SkyCalm-$Version.apk"
& "$PSScriptRoot\build.ps1" -Output $apk
$sig=(& "$Bt\apksigner.bat" verify --print-certs $apk | Select-String 'SHA-256').ToString()
if($sig -notmatch $Cert){throw "WRONG SIGNING KEY: $sig"}
"Certificate OK";(& "$Bt\aapt2.exe" dump badging $apk)[0]
$h=(Get-FileHash $apk).Hash.ToLower();"$h  SkyCalm-$Version.apk" | Out-File "$Root\outputs\SHA256-$Version.txt" -Encoding ascii;"SHA-256 $h"
