# Shared paths. Toolchain and key live next to the project and are not in git (see AGENTS.md).
$Root=Split-Path $PSScriptRoot
$Jdk=(Get-ChildItem "$Root\toolchain\java" -Directory -ErrorAction SilentlyContinue | Select-Object -First 1).FullName
$Sdk="$Root\toolchain\sdk"
$Bt="$Sdk\build-tools\35.0.0"
$KeyStore="$Root\keys\skycalm.keystore"
$Cert='df89369bce79156af65689b3d927a1f2bd22c23c0f79417d48ff0dfc6a7373cd'
if(!$Jdk -or !(Test-Path $Bt)){throw "Toolchain missing: need $Root\toolchain\java\<jdk-17> and $Sdk (build-tools 35.0.0, platforms android-35)"}
$env:JAVA_HOME=$Jdk;$env:Path="$Jdk\bin;$env:Path"
