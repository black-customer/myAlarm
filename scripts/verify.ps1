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

if (-not (Test-Path -LiteralPath $gradleCommand -PathType Leaf)) {
    throw "Gradle executable not found at $gradleCommand"
}

Push-Location $projectRoot
try {
    & $gradleCommand --no-daemon --stacktrace verifyProjectGuardrails verifyMergedManifestPolicy testDebugUnitTest lintDebug assembleDebug
    if ($LASTEXITCODE -ne 0) {
        throw "UpLock quality gate failed with exit code $LASTEXITCODE"
    }
}
finally {
    Pop-Location
}

Write-Host "UpLock quality gate passed: policies, JVM tests, Android Lint, and debug APK build."
