[CmdletBinding()]
param(
    [string]$DeviceSerial
)

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
$sdkRoot = if (-not [string]::IsNullOrWhiteSpace($env:ANDROID_SDK_ROOT)) {
    $env:ANDROID_SDK_ROOT
}
else {
    $env:ANDROID_HOME
}
if ([string]::IsNullOrWhiteSpace($sdkRoot)) {
    throw "ANDROID_SDK_ROOT or ANDROID_HOME must point to the Android SDK."
}

$adb = Join-Path $sdkRoot "platform-tools\adb.exe"
$apkSigner = Join-Path $sdkRoot "build-tools\35.0.0\apksigner.bat"
$debugApk = Join-Path $projectRoot "app\build\outputs\apk\debug\app-debug.apk"
$debugTestApk = Join-Path $projectRoot "app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk"
$probeDirectory = Join-Path $projectRoot "app\build\upgrade-probe"
$basePath = Join-Path $probeDirectory "UpLock-upgrade-probe-v2.apk"
$upgradePath = Join-Path $probeDirectory "UpLock-upgrade-probe-v3.apk"
$testApk = Join-Path $probeDirectory "UpLock-upgrade-probe-test.apk"
$expectedSigner = "3c4deeadc1a12fa36c605a6d9bc012ba82b11de5af83695c4925ac4a1a5cab49"
$serialArgs = if ([string]::IsNullOrWhiteSpace($DeviceSerial)) { @() } else { @("-s", $DeviceSerial) }

function Invoke-UpgradeProbeTest {
    param([Parameter(Mandatory = $true)][string]$MethodName)

    $output = @(
        & $adb @serialArgs shell am instrument -w -e class `
            "com.uplock.alarm.UpgradePersistenceProbeTest#$MethodName" `
            'com.uplock.alarm.test/androidx.test.runner.AndroidJUnitRunner' 2>&1
    )
    $exitCode = $LASTEXITCODE
    $output | ForEach-Object { Write-Host $_ }
    $joined = $output -join "`n"
    if (
        $exitCode -ne 0 -or
        $joined -notmatch '(?m)^OK \(' -or
        $joined -match '(?m)FAILURES|Process crashed|shortMsg='
    ) {
        throw "Upgrade persistence probe failed: $MethodName"
    }
}

$isEmulator = (& $adb @serialArgs shell getprop ro.kernel.qemu).Trim()
if ($isEmulator -ne "1") {
    throw "This destructive fixture probe is emulator-only. Use the manual checklist for a physical phone."
}

Push-Location $projectRoot
try {
    New-Item -ItemType Directory -Path $probeDirectory -Force | Out-Null
    & .\gradlew.bat --no-daemon assembleDebug assembleDebugAndroidTest `
        -PuplockVersionCode=2 -PuplockVersionName=upgrade-probe-v2
    if ($LASTEXITCODE -ne 0) { throw "Could not assemble the version 2 upgrade fixture." }
    Copy-Item -LiteralPath $debugApk -Destination $basePath -Force
    Copy-Item -LiteralPath $debugTestApk -Destination $testApk -Force

    & .\gradlew.bat --no-daemon assembleDebug `
        -PuplockVersionCode=3 -PuplockVersionName=upgrade-probe-v3
    if ($LASTEXITCODE -ne 0) { throw "Could not assemble the version 3 upgrade fixture." }
    Copy-Item -LiteralPath $debugApk -Destination $upgradePath -Force

    foreach ($apk in @($basePath, $upgradePath)) {
        $signerOutput = @(& $apkSigner verify --print-certs $apk 2>&1)
        $signerExitCode = $LASTEXITCODE
        $normalized = (($signerOutput -join "`n").ToLowerInvariant() -replace ":", "")
        if ($signerExitCode -ne 0 -or $normalized -notlike "*$expectedSigner*") {
            throw "Upgrade probe requires both APKs to use the stable UpLock signer: $apk"
        }
    }

    & $adb @serialArgs uninstall com.uplock.alarm | Out-Null
    & $adb @serialArgs uninstall com.uplock.alarm.test | Out-Null
    & $adb @serialArgs install $basePath
    if ($LASTEXITCODE -ne 0) { throw "Could not install the lower-version baseline APK." }
    & $adb @serialArgs install $testApk
    if ($LASTEXITCODE -ne 0) { throw "Could not install the upgrade probe test APK." }
    Invoke-UpgradeProbeTest -MethodName 'seedVersionTwoFixture'

    & $adb @serialArgs install -r $upgradePath
    if ($LASTEXITCODE -ne 0) { throw "The stable-signer in-place upgrade failed." }
    Invoke-UpgradeProbeTest -MethodName 'verifyVersionThreeFixture'
}
finally {
    Pop-Location
}

Write-Host "Stable-signer emulator upgrade probe passed and retained all alarm fields and the NFC credential."
