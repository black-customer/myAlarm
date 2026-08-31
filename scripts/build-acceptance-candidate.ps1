[CmdletBinding()]
param(
    [string]$GradleExecutable
)

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
$wrapper = Join-Path $projectRoot "gradlew.bat"
$gradleCommand = if ([string]::IsNullOrWhiteSpace($GradleExecutable)) { $wrapper } else { $GradleExecutable }
$verifyScript = Join-Path $PSScriptRoot "verify.ps1"
$verifyDeviceScript = Join-Path $PSScriptRoot "verify-device.ps1"
$candidateApk = Join-Path $projectRoot "app\build\outputs\apk\acceptance\app-acceptance.apk"
$candidateMetadata = Join-Path $projectRoot "app\build\outputs\apk\acceptance\output-metadata.json"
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
    & $verifyDeviceScript -GradleExecutable $gradleCommand
    & $gradleCommand --no-daemon --stacktrace `
        verifyAlphaSigningConfiguration verifyAcceptanceMergedManifestPolicy assembleAcceptance
    if ($LASTEXITCODE -ne 0) {
        throw "UpLock acceptance candidate assembly failed with exit code $LASTEXITCODE"
    }
    if (-not (Test-Path -LiteralPath $candidateApk -PathType Leaf)) {
        throw "Acceptance candidate was not generated at $candidateApk"
    }
    $metadata = Get-Content -LiteralPath $candidateMetadata -Raw | ConvertFrom-Json
    $element = @($metadata.elements)[0]
    if ($element.versionCode -ne 3 -or $element.versionName -ne "0.2.0-alpha.2-acceptance") {
        throw "Unexpected acceptance identity: $($element.versionName) ($($element.versionCode))."
    }

    $signerOutput = @(& $apkSigner verify --print-certs $candidateApk 2>&1)
    $signerExitCode = $LASTEXITCODE
    $normalized = (($signerOutput -join "`n").ToLowerInvariant() -replace ":", "")
    if ($signerExitCode -ne 0 -or $normalized -notlike "*$expectedSigner*") {
        throw "Acceptance candidate does not use the stable UpLock certificate."
    }
    $artifact = Get-Item -LiteralPath $candidateApk
    $hash = Get-FileHash -Algorithm SHA256 -LiteralPath $artifact.FullName
}
finally {
    Pop-Location
}

Write-Host "UpLock acceptance candidate passed host/device gates and signer verification."
Write-Host "USB/ADB QA only; do not distribute or copy this file into dist/."
Write-Host "APK: $($artifact.FullName)"
Write-Host "Bytes: $($artifact.Length)"
Write-Host "SHA-256: $($hash.Hash)"
