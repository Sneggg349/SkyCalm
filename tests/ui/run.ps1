# UI tests on Robolectric: renders screens and widgets to PNG and checks texts.
# Usage: tests\ui\run.ps1 -Test New39 [-Out D:\shots] [-Props '-Dlang=ru','-Dtheme=light']
# Classes: Shots Skies Taps Oblasts Migr New36 New37 New38 New39. Oblasts needs -Props "-Dplaces=$PSScriptRoot\places.txt".
# Needs a fresh build first (build\classes, build\unsigned.apk): run scripts\build.ps1.
param([string]$Test='New39',[string]$Out="$PSScriptRoot\out",[string[]]$Props=@())
$ErrorActionPreference='Stop'
$ui=$PSScriptRoot;$root=Split-Path (Split-Path $ui);$b="$root\build"
$jdk=(Get-ChildItem "$root\toolchain\java" -Directory | Select-Object -First 1).FullName;$android="$root\toolchain\sdk\platforms\android-35\android.jar"
if(!(Test-Path "$ui\lib")){python "$ui\fetch_libs.py";if($LASTEXITCODE -ne 0){throw 'fetch_libs failed'}}
if(!(Test-Path "$b\unsigned.apk")){throw 'Build first: scripts\build.ps1'}
$cls="$ui\cls";New-Item -ItemType Directory -Force $Out,"$cls\com\android\tools","$ui\tmp","$ui\.home" | Out-Null
$m=("$root\app\src\main\AndroidManifest.xml","$b\unsigned.apk","$root\app\src\main\assets") -replace '\\','/'
"android_merged_manifest=$($m[0])`nandroid_resource_apk=$($m[1])`nandroid_merged_assets=$($m[2])`nandroid_custom_package=ua.skycalm.app`n" | Set-Content "$cls\com\android\tools\test_config.properties" -Encoding ascii
$cp=(@($cls,"$b\classes","$root\app\libs\jsoup-1.18.3.jar")+(Get-ChildItem "$ui\lib\*.jar" | ForEach-Object FullName)) -join ';'
& "$jdk\bin\javac.exe" -nowarn -encoding UTF-8 -cp "$cp;$android" -d $cls (Get-ChildItem "$ui\src\*.java" | ForEach-Object FullName)
if($LASTEXITCODE -ne 0){throw 'Compile failed'}
& "$jdk\bin\java.exe" -Xmx1500m '-Duser.language=uk' "-Djava.io.tmpdir=$ui\tmp" "-Duser.home=$ui\.home" "-Dshots=$Out" @Props -cp "$cp;$android" org.junit.runner.JUnitCore "ua.skycalm.app.$Test"
if($LASTEXITCODE -ne 0){throw "Test $Test failed"}
