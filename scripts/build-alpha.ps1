[CmdletBinding()]
param(
    [string]$GradleExecutable
)

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
$wrapper = Join-Path $projectRoot "gradlew.bat"
$gradleCommand = if ([string]::IsNullOrWhiteSpace($GradleExecutable)) {
    $wrapper
}
else {
    $GradleExecutable
}
$verifyScript = Join-Path $PSScriptRoot "verify.ps1"
$releaseApk = Join-Path $projectRoot "app\build\outputs\apk\release\app-release.apk"
$distributionDirectory = Join-Path $projectRoot "dist"
$distributionApk = Join-Path $distributionDirectory "UpLock-alpha-0.2.0-alpha.1.apk"
$expectedSigner = "3c4deeadc1a12fa36c605a6d9bc012ba82b11de5af83695c4925ac4a1a5cab49"
$sdkRoot = if (-not [string]::IsNullOrWhiteSpace($env:ANDROID_SDK_ROOT)) {
    $env:ANDROID_SDK_ROOT
}
else {
    $env:ANDROID_HOME
}

if (-not (Test-Path -LiteralPath $gradleCommand -PathType Leaf)) {
    throw "Gradle executable not found at $gradleCommand"
}
if ([string]::IsNullOrWhiteSpace($sdkRoot)) {
    throw "ANDROID_SDK_ROOT or ANDROID_HOME must point to the Android SDK."
}
$apkSigner = Join-Path $sdkRoot "build-tools\35.0.0\apksigner.bat"
if (-not (Test-Path -LiteralPath $apkSigner -PathType Leaf)) {
    throw "Pinned apksigner was not found at $apkSigner"
}

Push-Location $projectRoot
try {
    & $verifyScript -GradleExecutable $gradleCommand
    & $gradleCommand --no-daemon --stacktrace verifyAlphaSigningConfiguration verifyReleaseMergedManifestPolicy assembleRelease
    if ($LASTEXITCODE -ne 0) {
        throw "UpLock alpha assembly failed with exit code $LASTEXITCODE"
    }
    if (-not (Test-Path -LiteralPath $releaseApk -PathType Leaf)) {
        throw "Signed release APK was not generated at $releaseApk"
    }

    $signerOutput = @(& $apkSigner verify --print-certs $releaseApk 2>&1)
    if ($LASTEXITCODE -ne 0) {
        throw "APK signature verification failed: $($signerOutput -join [Environment]::NewLine)"
    }
    $normalizedSignerOutput = (($signerOutput -join "`n").ToLowerInvariant() -replace ":", "")
    if ($normalizedSignerOutput -notlike "*$expectedSigner*") {
        throw "Refusing to publish an APK signed by an unexpected certificate."
    }

    New-Item -ItemType Directory -Path $distributionDirectory -Force | Out-Null
    Copy-Item -LiteralPath $releaseApk -Destination $distributionApk -Force
    $artifact = Get-Item -LiteralPath $distributionApk
    $hash = Get-FileHash -Algorithm SHA256 -LiteralPath $artifact.FullName
}
finally {
    Pop-Location
}

Write-Host "UpLock signed alpha passed the quality gate and signer verification."
Write-Host "APK: $($artifact.FullName)"
Write-Host "Bytes: $($artifact.Length)"
Write-Host "SHA-256: $($hash.Hash)"
