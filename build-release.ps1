# Builds the release APK (to install directly) and the app bundle (to upload to Google Play),
# and signs both with your own key.
#
# The first run creates the key in signing\photo-pdf-release.jks and asks you to choose its password.
# Every run asks for that password twice, once for the APK and once for the app bundle. It is never stored.
#
# Keep a backup of the key file and remember the password: an update of the app can only be installed
# over an existing installation if it is signed with the same key. On Google Play it is your upload key.

$ErrorActionPreference = 'Stop'

$root = $PSScriptRoot
$keystore = Join-Path $root 'signing\photo-pdf-release.jks'
$keyAlias = 'photo-pdf'
$apkDir = Join-Path $root 'app\build\outputs\apk\release'
$unsignedApk = Join-Path $apkDir 'app-release-unsigned.apk'
$signedApk = Join-Path $apkDir 'BlattPDF.apk'
$bundleDir = Join-Path $root 'app\build\outputs\bundle\release'
$unsignedBundle = Join-Path $bundleDir 'app-release.aab'
$signedBundle = Join-Path $bundleDir 'BlattPDF.aab'

$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$buildTools = Get-ChildItem (Join-Path $sdk 'build-tools') -Directory |
    Sort-Object { [version]($_.Name -replace '-.*$', '') } |
    Select-Object -Last 1
$apksigner = Join-Path $buildTools.FullName 'apksigner.bat'

function Get-JdkTool([string] $name) {
    if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME "bin\$name.exe" } else { $name }
}
$keytool = Get-JdkTool 'keytool'
$jarsigner = Get-JdkTool 'jarsigner'

function Assert-Success([string] $step) {
    if ($LASTEXITCODE -ne 0) { throw "$step failed (exit code $LASTEXITCODE)." }
}

if (-not (Test-Path $keystore)) {
    Write-Host "Creating your signing key. Choose a password and type it twice (it is not shown)." -ForegroundColor Cyan
    New-Item -ItemType Directory -Force (Split-Path $keystore) | Out-Null
    & $keytool -genkeypair -keystore $keystore -alias $keyAlias -keyalg RSA -keysize 4096 -validity 10000 -dname 'CN=BlattPDF'
    Assert-Success 'Creating the key'
}

Write-Host 'Building the release APK and app bundle...' -ForegroundColor Cyan
& (Join-Path $root 'gradlew.bat') ':app:assembleRelease' ':app:bundleRelease' '--console=plain' '-q'
Assert-Success 'The build'

# The signing tools ask for the password themselves. They read it from the console the same way keytool did
# when it created the key, so a password with letters like ä or § matches.
Write-Host 'Signing the APK. Type your key password (it is not shown).' -ForegroundColor Cyan
& $apksigner sign --ks $keystore --ks-key-alias $keyAlias --out $signedApk $unsignedApk
Assert-Success 'Signing the APK'

Write-Host 'Signing the app bundle. Type your key password again.' -ForegroundColor Cyan
& $jarsigner -keystore $keystore -sigalg SHA256withRSA -digestalg SHA-256 -signedjar $signedBundle $unsignedBundle $keyAlias
Assert-Success 'Signing the app bundle'

& $apksigner verify --print-certs $signedApk
Assert-Success 'Verifying the APK'
& $jarsigner -verify $signedBundle
Assert-Success 'Verifying the app bundle'
Write-Host 'jarsigner warns that the certificate is self-signed and has no timestamp: that is normal for Android apps.' -ForegroundColor DarkGray

Write-Host ''
Write-Host "Signed APK, to install directly:    $signedApk" -ForegroundColor Green
Write-Host "Signed app bundle, for Google Play: $signedBundle" -ForegroundColor Green
