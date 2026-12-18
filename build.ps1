param(
 [string]$JavaHome,
 [string]$AndroidSdk,
 [string]$KeyStore,
 [string]$Output
)
$ErrorActionPreference='Stop'
$project=$PSScriptRoot
if (!$JavaHome) { $JavaHome=$env:JAVA_HOME }
if (!$AndroidSdk) { $AndroidSdk=$env:ANDROID_HOME }
if (!$JavaHome -or !$AndroidSdk) { throw 'Set -JavaHome and -AndroidSdk (JDK 17, Android SDK 35 / build-tools 35.0.0).' }
$env:JAVA_HOME=$JavaHome
$build=Join-Path $project 'build'
New-Item -ItemType Directory -Force $build,(Join-Path $build 'classes'),(Join-Path $build 'gen'),(Join-Path $build 'dex') | Out-Null
$bt=Join-Path $AndroidSdk 'build-tools\35.0.0'
$android=Join-Path $AndroidSdk 'platforms\android-35\android.jar'
$java=Join-Path $JavaHome 'bin'
function Check { if($LASTEXITCODE -ne 0){throw "Build command failed: $LASTEXITCODE"} }
& "$bt\aapt2.exe" compile --dir "$project\app\src\main\res" -o "$build\res.zip"
Check
& "$bt\aapt2.exe" link -o "$build\unsigned.apk" -I $android --manifest "$project\app\src\main\AndroidManifest.xml" --java "$build\gen" --min-sdk-version 26 --target-sdk-version 35 --auto-add-overlay -A "$project\app\src\main\assets" "$build\res.zip"
Check
$sources=@(Get-ChildItem "$project\app\src\main\java","$build\gen" -Recurse -Filter *.java | ForEach-Object { '"'+$_.FullName.Replace('\','/')+'"' })
[IO.File]::WriteAllLines("$build\sources.txt",$sources,(New-Object Text.UTF8Encoding($false)))
& "$java\javac.exe" -encoding UTF-8 -source 8 -target 8 -classpath "$android;$project\app\libs\jsoup-1.18.3.jar" -d "$build\classes" "@$build\sources.txt"
Check
& "$java\jar.exe" "-J-Djava.io.tmpdir=$build" cf "$build\app.jar" -C "$build\classes" .
Check
& "$bt\d8.bat" --min-api 26 --lib $android --output "$build\dex" "$build\app.jar" "$project\app\libs\jsoup-1.18.3.jar"
Check
& "$java\jar.exe" "-J-Djava.io.tmpdir=$build" uf "$build\unsigned.apk" -C "$build\dex" classes.dex
Check
& "$bt\zipalign.exe" -f 4 "$build\unsigned.apk" "$build\aligned.apk"
Check
if(!$KeyStore){$KeyStore=Join-Path $build 'personal-debug.keystore'}
if(!(Test-Path -LiteralPath $KeyStore)){
 & "$java\keytool.exe" -genkeypair -keystore $KeyStore -storepass android -keypass android -alias androiddebugkey -dname 'CN=SkyCalm Personal Build,O=Personal,C=UA' -keyalg RSA -keysize 2048 -validity 10000
 Check
}
if(!$Output){$Output=Join-Path $build 'SkyCalm.apk'}
& "$bt\apksigner.bat" sign --ks $KeyStore --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android --out $Output "$build\aligned.apk"
Check
& "$bt\apksigner.bat" verify --verbose $Output
Check
Write-Output "APK: $Output"




