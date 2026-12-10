# Builds the release APK and signs it with your own key.
#
# The first run creates the key in signing\photo-pdf-release.jks and asks you to choose its password.
# Every run asks for that password when signing; it is never stored anywhere.
#
# Keep a backup of the key file and remember the password: an update of the app can only be installed
# over an existing installation if it is signed with the same key.

$ErrorActionPreference = 'Stop'

$root = $PSScriptRoot
$keystore = Join-Path $root 'signing\photo-pdf-release.jks'
$keyAlias = 'photo-pdf'
$releaseDir = Join-Path $root 'app\build\outputs\apk\release'
$unsignedApk = Join-Path $releaseDir 'app-release-unsigned.apk'
$signedApk = Join-Path $releaseDir 'PhotoToPdf.apk'

$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$buildTools = Get-ChildItem (Join-Path $sdk 'build-tools') -Directory |
    Sort-Object { [version]($_.Name -replace '-.*$', '') } |
    Select-Object -Last 1
$apksigner = Join-Path $buildTools.FullName 'apksigner.bat'
$keytool = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\keytool.exe' } else { 'keytool' }

function Assert-Success([string] $step) {
    if ($LASTEXITCODE -ne 0) { throw "$step failed (exit code $LASTEXITCODE)." }
}

if (-not (Test-Path $keystore)) {
    Write-Host "Creating your signing key. Choose a password and type it twice (it is not shown)." -ForegroundColor Cyan
    New-Item -ItemType Directory -Force (Split-Path $keystore) | Out-Null
    & $keytool -genkeypair -keystore $keystore -alias $keyAlias -keyalg RSA -keysize 4096 -validity 10000 -dname 'CN=Photo to PDF'
    Assert-Success 'Creating the key'
}

Write-Host 'Building the release APK...' -ForegroundColor Cyan
& (Join-Path $root 'gradlew.bat') ':app:assembleRelease' '--console=plain' '-q'
Assert-Success 'The build'

Write-Host 'Signing. Type your key password.' -ForegroundColor Cyan
& $apksigner sign --ks $keystore --ks-key-alias $keyAlias --out $signedApk $unsignedApk
Assert-Success 'Signing'

& $apksigner verify --print-certs $signedApk
Assert-Success 'Verifying the signature'

Write-Host ''
Write-Host "Signed APK: $signedApk" -ForegroundColor Green
