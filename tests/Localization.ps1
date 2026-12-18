$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot
$folders=@('values','values-uk','values-ru','values-en')
$sets=@{}
foreach($folder in $folders){
 [xml]$xml=Get-Content "$root/app/src/main/res/$folder/translations.xml" -Raw -Encoding UTF8
 $entries=@{};foreach($node in $xml.resources.string){
  if($entries.ContainsKey($node.name)){throw "Duplicate key: $folder/$($node.name)"}
  if([string]::IsNullOrWhiteSpace($node.InnerText)){throw "Empty translation: $folder/$($node.name)"}
  $entries[$node.name]=$node.InnerText
 }
 $sets[$folder]=$entries
}
$base=$sets['values']
foreach($folder in $folders){
 if($sets[$folder].Count -ne $base.Count){throw "Resource count mismatch: $folder"}
 foreach($key in $base.Keys){
  if(!$sets[$folder].ContainsKey($key)){throw "Missing translation: $folder/$key"}
  if(([regex]::Matches($base[$key],'%s')).Count -ne ([regex]::Matches($sets[$folder][$key],'%s')).Count){throw "Placeholder mismatch: $folder/$key"}
  if($base[$key] -ne $sets['values-uk'][$key]){throw "Default is not Ukrainian: $key"}
 }
}
foreach($file in Get-ChildItem "$root/app/src/main/java" -Recurse -Filter *.java){
 $source=Get-Content $file.FullName -Raw -Encoding UTF8
 foreach($match in [regex]::Matches($source,'R\.string\.((?:ui_|geo_|auto_|feat_)[a-zA-Z0-9_]+)')){
  if(!$base.ContainsKey($match.Groups[1].Value)){throw "Undefined resource in $($file.Name): $match"}
 }
 if($file.Name -in @('MainActivity.java','SkyWidget.java','MapActivity.java','MonitorService.java','StatusNotifications.java')){
  foreach($match in [regex]::Matches($source,'"([^"\\]|\\.)*"')){
   if($match.Value -match '[А-Яа-яІіЇїЄє]' -and $match.Value -notin @('"Українська"','"Русский"')){throw "Untranslated UI literal in $($file.Name): $match"}
  }
 }
}
Write-Output "$($base.Count) strings: Ukrainian default, Ukrainian/Russian/English coverage, placeholder parity and UI resource references verified."


