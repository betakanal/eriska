param([Parameter(Mandatory)][string]$Notes)
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
if((git status --porcelain) -or (git branch --show-current) -ne 'main'){throw 'Commit changes on main first'}
$sha=git rev-parse HEAD
$repo='betakanal/eriska'
if((git remote get-url origin) -ne "https://github.com/$repo.git"){throw 'Unexpected origin'}
if(!$env:GH_TOKEN){throw 'Set GH_TOKEN for release publishing'}
$headers=@{Authorization="Bearer $env:GH_TOKEN"}
$api="https://api.github.com/repos/$repo/releases"
$m=([xml](Get-Content app/AndroidManifest.xml -Raw)).manifest
$name="eriska-$($m.versionCode).apk"
$versions=(Invoke-RestMethod $api -Headers $headers) | ForEach-Object {$_.assets} | ForEach-Object {if($_.name -match '^eriska-(\d+)\.apk$'){[long]$Matches[1]}}
if($versions -and ($versions|Measure-Object -Maximum).Maximum -ge [long]$m.versionCode){throw 'Increase versionCode and versionName first'}
./build.ps1
$file='dist/eriska.apk'
$cert=& "$env:ANDROID_HOME/build-tools/35.0.0/apksigner.bat" verify --print-certs $file
if($LASTEXITCODE -or !($cert -match 'ad96f14f8c6b77ff6d7bd10240589423923d9885ef3bd90701bab25bd08f0574')){throw 'Unexpected signing certificate'}
if((git status --porcelain) -or (git rev-parse HEAD) -ne $sha){throw 'Working tree changed'}
git push -u origin main
if($LASTEXITCODE){throw 'Push failed'}
$body=@{tag_name="v$($m.versionName)";target_commitish=$sha;name="eriska $($m.versionName)";body=$Notes;draft=$true;prerelease=$false}|ConvertTo-Json
$r=Invoke-RestMethod $api -Headers $headers -Method Post -ContentType 'application/json' -Body ([Text.Encoding]::UTF8.GetBytes($body))
$id=$r.id
Write-Host "Draft $id"
$a=Invoke-RestMethod "https://uploads.github.com/repos/$repo/releases/$id/assets?name=$name" -Headers $headers -Method Post -InFile $file -ContentType 'application/vnd.android.package-archive'
if($a.digest -ne "sha256:$((Get-FileHash $file).Hash)"){throw 'Check draft asset digest'}
(Invoke-RestMethod "$api/$id" -Headers $headers -Method Patch -ContentType 'application/json' -Body '{"draft":false,"prerelease":false,"make_latest":"true"}').html_url
