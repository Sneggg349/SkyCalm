param([string]$JavaHome=$env:JAVA_HOME)
$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot
$testwork=Join-Path $PSScriptRoot 'work'
New-Item -ItemType Directory -Force $testwork,"$testwork\classes" | Out-Null
Invoke-WebRequest 'https://repo.maven.apache.org/maven2/org/json/json/20240303/json-20240303.jar' -OutFile "$testwork\json.jar"
$channels=@{ 'aeris.html'='AerisRimor'; 'nebo.html'='kyiv_nebo'; 'sk.html'='SK_DM_SK' }
foreach($name in $channels.Keys){Invoke-WebRequest ('https://t.me/s/'+$channels[$name]) -OutFile "$testwork\$name"}
$cp="$root\app\libs\jsoup-1.18.3.jar;$testwork\json.jar"
& "$JavaHome\bin\javac.exe" -encoding UTF-8 -cp $cp -d "$testwork\classes" "$root\app\src\main\java\ua\skycalm\app\Engine.java" "$root\app\src\main\java\ua\skycalm\app\AlertData.java" "$root\app\src\main\java\ua\skycalm\app\NoticePolicy.java" "$root\app\src\main\java\ua\skycalm\app\MonitorPolicy.java" "$root\app\src\main\java\ua\skycalm\app\GeoIndex.java" "$root\app\src\main\java\ua\skycalm\app\MapAlerts.java" "$root\app\src\main\java\ua\skycalm\app\ImpactFilter.java" "$root\app\src\main\java\ua\skycalm\app\Regions.java" "$root\app\src\main\java\ua\skycalm\app\AlertHistory.java" "$root\app\src\main\java\ua\skycalm\app\Power.java" "$root\app\src\main\java\ua\skycalm\app\Weather.java" "$root\app\src\main\java\ua\skycalm\app\Home.java" "$root\app\src\main\java\ua\skycalm\app\City.java" "$root\app\src\main\java\ua\skycalm\app\Spots.java" "$root\app\src\main\java\ua\skycalm\app\Danger.java" "$root\app\src\main\java\ua\skycalm\app\Bearing.java" "$root\app\src\main\java\ua\skycalm\app\Finder.java" "$root\app\src\main\java\ua\skycalm\app\Local.java" "$root\app\src\main\java\ua\skycalm\app\Regions.java" "$PSScriptRoot\RegionalChecks.java" "$PSScriptRoot\Checks.java"
if($LASTEXITCODE -ne 0){throw 'Compilation failed'}
& "$JavaHome\bin\java.exe" -cp "$testwork\classes;$cp" ua.skycalm.app.Checks $testwork
if($LASTEXITCODE -ne 0){throw 'Tests failed'}




& "$JavaHome\bin\java.exe" -cp "$testwork\classes;$cp" ua.skycalm.app.RegionalChecks "$root\app\src\main\assets\regions.bin"
if($LASTEXITCODE -ne 0){throw "Regional tests failed"}
