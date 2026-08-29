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
$appApk = Join-Path $projectRoot "app\build\outputs\apk\debug\app-debug.apk"
$testApk = Join-Path $projectRoot "app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk"
$serialArgs = if ([string]::IsNullOrWhiteSpace($DeviceSerial)) { @() } else { @("-s", $DeviceSerial) }

function Invoke-ProbeTest {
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
        throw "Process-restart probe failed: $MethodName"
    }
}

function Get-AppPid {
    $value = ((@(& $adb @serialArgs shell pidof com.uplock.alarm)) -join " ").Trim()
    if ([string]::IsNullOrWhiteSpace($value)) { return $null }
    return ($value -split '\s+')[0]
}

if ((& $adb @serialArgs shell getprop ro.kernel.qemu).Trim() -ne "1") {
    throw "This destructive process-restart probe is emulator-only."
}

Push-Location $projectRoot
try {
    & .\gradlew.bat --no-daemon assembleDebug assembleDebugAndroidTest
    if ($LASTEXITCODE -ne 0) { throw "Could not assemble the process-restart probe APKs." }
    & $adb @serialArgs install -r $appApk
    if ($LASTEXITCODE -ne 0) { throw "Could not install the process-restart app fixture." }
    & $adb @serialArgs install -r $testApk
    if ($LASTEXITCODE -ne 0) { throw "Could not install the process-restart test fixture." }
    & $adb @serialArgs shell pm grant com.uplock.alarm android.permission.POST_NOTIFICATIONS | Out-Null
    & $adb @serialArgs shell appops set com.uplock.alarm SCHEDULE_EXACT_ALARM allow | Out-Null

    Invoke-ProbeTest -MethodName 'scheduleProcessRestartFixture'
    $pidDeadline = [DateTime]::UtcNow.AddSeconds(15)
    $originalPid = $null
    while ([DateTime]::UtcNow -lt $pidDeadline) {
        $candidatePid = Get-AppPid
        $services = ((@(& $adb @serialArgs shell dumpsys activity services com.uplock.alarm)) -join "`n")
        if (
            -not [string]::IsNullOrWhiteSpace($candidatePid) -and
            $services -match 'AlarmRingingService' -and
            $services -match 'isForeground=true'
        ) {
            $originalPid = $candidatePid
            break
        }
        Start-Sleep -Milliseconds 250
    }
    if ([string]::IsNullOrWhiteSpace($originalPid)) {
        throw "The scheduled alarm did not establish a foreground ringing Service."
    }

    & $adb @serialArgs shell run-as com.uplock.alarm kill -9 $originalPid
    $restartDeadline = [DateTime]::UtcNow.AddSeconds(30)
    $restartedPid = $null
    while ([DateTime]::UtcNow -lt $restartDeadline) {
        $candidatePid = Get-AppPid
        $services = ((@(& $adb @serialArgs shell dumpsys activity services com.uplock.alarm)) -join "`n")
        if (
            -not [string]::IsNullOrWhiteSpace($candidatePid) -and
            $candidatePid -ne $originalPid -and
            $services -match 'AlarmRingingService' -and
            $services -match 'isForeground=true'
        ) {
            $restartedPid = $candidatePid
            break
        }
        Start-Sleep -Milliseconds 250
    }
    if ([string]::IsNullOrWhiteSpace($restartedPid)) {
        throw "Android did not restart the START_STICKY ringing Service after process death."
    }

    & $adb @serialArgs shell am start -W -n com.uplock.alarm/.MainActivity | Out-Null
    $activityDeadline = [DateTime]::UtcNow.AddSeconds(10)
    $ringingActivityResumed = $false
    while ([DateTime]::UtcNow -lt $activityDeadline) {
        $activities = (& $adb @serialArgs shell dumpsys activity activities) -join "`n"
        if ($activities -match 'topResumedActivity=.*com\.uplock\.alarm/\.AlarmRingingActivity') {
            $ringingActivityResumed = $true
            break
        }
        Start-Sleep -Milliseconds 250
    }
    if (-not $ringingActivityResumed) {
        throw "Opening UpLock after process restart did not resume AlarmRingingActivity."
    }

}
finally {
    & $adb @serialArgs shell am force-stop com.uplock.alarm | Out-Null
    Pop-Location
}

Write-Host "Emulator process-death probe passed: START_STICKY restarted ringing and launcher entry returned to the challenge Activity."
