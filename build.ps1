$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
if(!$env:ANDROID_HOME -or !$env:JAVA_HOME){throw 'Set ANDROID_HOME and JAVA_HOME'}
$env:PATH="$env:JAVA_HOME\bin;$env:ANDROID_HOME\build-tools\35.0.0;$env:PATH"
function Verify-Build {if ($LASTEXITCODE -ne 0){throw "Build failed $LASTEXITCODE"}}
node ui.cjs
Verify-Build
New-Item -ItemType Directory -Force classes,dex,dist|Out-Null
aapt2 compile --dir app/res -o res.zip
Verify-Build
aapt2 link -I $env:ANDROID_HOME/platforms/android-35/android.jar --manifest app/AndroidManifest.xml -A app/assets -o base.apk res.zip
Verify-Build
javac -encoding UTF-8 --release 8 -cp "$env:ANDROID_HOME/platforms/android-35/android.jar;xz.jar;compress.jar" -d classes (Get-ChildItem app/src/*.java).FullName
Verify-Build
jar cf classes.jar -C classes .
Verify-Build
d8.bat --min-api 30 --lib $env:ANDROID_HOME/platforms/android-35/android.jar --output dex classes.jar xz.jar compress.jar
Verify-Build
py -c "import zipfile,pathlib;z=zipfile.ZipFile('base.apk','a');z.write('dex/classes.dex','classes.dex',8);[z.write(p,p.relative_to('app').as_posix(),8) for p in pathlib.Path('app/lib').rglob('*.so')];z.close()"
Verify-Build
zipalign -f -p 4 base.apk aligned.apk
Verify-Build
$signDir=if($env:ERISKA_SIGN_DIR){$env:ERISKA_SIGN_DIR}else{Join-Path $PSScriptRoot ".signing"}
New-Item -Type Directory -Force $signDir|Out-Null
if(!(Test-Path "$signDir/signing.p12")){
 $env:KS_PASS=[guid]::NewGuid().ToString('N')
 Set-Content -Path "$signDir/local.pass" -Value $env:KS_PASS -NoNewline
 keytool -genkeypair -keystore "$signDir/signing.p12" -storepass:env KS_PASS -alias lafix -dname "CN=lafix Host" -keyalg RSA -keysize 3072 -validity 9000
 Verify-Build
}
$env:KS_PASS=Get-Content "$signDir/local.pass" -Raw
apksigner.bat sign --ks "$signDir/signing.p12" --ks-pass env:KS_PASS --out dist/eriska.apk aligned.apk
Verify-Build
apksigner.bat verify --verbose dist/eriska.apk
Verify-Build
$ver=([xml](Get-Content app/AndroidManifest.xml -Raw)).manifest.versionName
Copy-Item dist/eriska.apk "dist/eriska-$ver.apk" -Force
Copy-Item dist/eriska.apk.idsig "dist/eriska-$ver.apk.idsig" -Force
Write-Host "eriska-$ver.apk"
