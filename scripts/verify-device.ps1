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
    & $gradleCommand --no-daemon --stacktrace connectedDebugAndroidTest
    if ($LASTEXITCODE -ne 0) {
        throw "UpLock device gate failed with exit code $LASTEXITCODE"
    }
}
finally {
    Pop-Location
}

Write-Host "UpLock device gate passed: debug instrumented tests completed on the connected Android target."
