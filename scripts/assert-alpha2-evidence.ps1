[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$EvidencePath
)

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
$evidenceRoot = [IO.Path]::GetFullPath((Join-Path $projectRoot "docs\evidence")) + [IO.Path]::DirectorySeparatorChar
$resolvedEvidence = [IO.Path]::GetFullPath((Resolve-Path -LiteralPath $EvidencePath).Path)

if (-not $resolvedEvidence.StartsWith($evidenceRoot, [StringComparison]::OrdinalIgnoreCase)) {
    throw "Physical evidence must be a checked-in record under docs/evidence/."
}

$content = Get-Content -LiteralPath $resolvedEvidence -Raw
$requiredPatterns = @(
    '(?m)^Release gate:\s*PASS\s*$',
    '(?m)^Version code:\s*3\s*$',
    '(?m)^Signer SHA-256:\s*3C:4D:EE:AD:C1:A1:2F:A3:6C:60:5A:6D:9B:C0:12:BA:82:B1:1D:E5:AF:83:69:5C:49:25:AC:4A:1A:5C:AB:49\s*$',
    '(?m)^Host quality gate:\s*PASS\s*$',
    '(?m)^Device test gate:\s*PASS\s*$',
    '(?m)^Android 16 emulator regression:\s*PASS\s*$',
    '(?m)^Android 12\+ physical QR core:\s*PASS\s*$',
    '(?m)^In-place upgrade retention:\s*PASS\s*$',
    '(?m)^Invalid credential dismissals:\s*0\s*$',
    '(?m)^NFC acceptance:\s*(PASS|NOT COMPLETED)\s*$'
)

foreach ($pattern in $requiredPatterns) {
    if ($content -notmatch $pattern) {
        throw "Alpha.2 release evidence is incomplete or not passing: $resolvedEvidence"
    }
}

$identityPatterns = @(
    '(?m)^Physical device:\s*(?!NOT RUN|TBD|NONE).+\S\s*$',
    '(?m)^Android version:\s*(?!NOT RUN|TBD|NONE).+\S\s*$'
)
foreach ($pattern in $identityPatterns) {
    if ($content -notmatch $pattern) {
        throw "Alpha.2 release evidence must name the physical device and Android version."
    }
}

Write-Host "Alpha.2 physical release evidence passed: $resolvedEvidence"
