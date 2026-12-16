$ErrorActionPreference = 'Stop'

$RepositoryRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$ReleaseScript = Join-Path $RepositoryRoot 'scripts/build_release.ps1'
$TestRoot = Join-Path ([System.IO.Path]::GetTempPath()) ("tgcloud-release-preflight-" + [guid]::NewGuid().ToString('N'))
$OriginalLocation = (Get-Location).Path
$EnvironmentNames = @(
    'ANDROID_HOME',
    'ANDROID_SDK_ROOT',
    'ANDROID_KEYSTORE_PATH',
    'KEYSTORE_PASSWORD',
    'KEY_ALIAS',
    'KEY_PASSWORD'
)
$OriginalEnvironment = @{}
foreach ($Name in $EnvironmentNames) {
    $OriginalEnvironment[$Name] = [Environment]::GetEnvironmentVariable($Name, 'Process')
}

try {
    $ScriptsDirectory = Join-Path $TestRoot 'scripts'
    New-Item -ItemType Directory -Path $ScriptsDirectory -Force | Out-Null
    Copy-Item -LiteralPath $ReleaseScript -Destination (Join-Path $ScriptsDirectory 'build_release.ps1')

    $GradleMarker = Join-Path $TestRoot 'gradle-was-invoked.txt'
    $GradleStub = Join-Path $TestRoot 'gradlew.bat'
    $GradleStubContents = "@echo off`r`necho invoked > `"$GradleMarker`"`r`nexit /b 0`r`n"
    [System.IO.File]::WriteAllText($GradleStub, $GradleStubContents, [System.Text.Encoding]::ASCII)

    $env:ANDROID_HOME = Join-Path $TestRoot 'sdk-not-required'
    Remove-Item Env:ANDROID_SDK_ROOT -ErrorAction SilentlyContinue
    $env:ANDROID_KEYSTORE_PATH = Join-Path $TestRoot 'missing-release-key.jks'
    $env:KEYSTORE_PASSWORD = 'test-only-password'
    $env:KEY_ALIAS = 'test-only-alias'
    $env:KEY_PASSWORD = 'test-only-password'

    $ReleaseError = $null
    Push-Location -LiteralPath $TestRoot
    try {
        try {
            & (Join-Path $ScriptsDirectory 'build_release.ps1')
        } catch {
            $ReleaseError = $_.Exception.Message
        }
    } finally {
        Pop-Location
    }

    if ($ReleaseError -notlike 'Release keystore not found:*') {
        throw "Expected the missing-keystore preflight error, got: $ReleaseError"
    }
    if (Test-Path -LiteralPath $GradleMarker) {
        throw 'The PowerShell release script invoked Gradle before rejecting the missing keystore.'
    }

    Write-Output 'PowerShell release preflight rejected a missing keystore before invoking Gradle.'
} finally {
    foreach ($Name in $EnvironmentNames) {
        $Value = $OriginalEnvironment[$Name]
        if ($null -eq $Value) {
            Remove-Item "Env:$Name" -ErrorAction SilentlyContinue
        } else {
            [Environment]::SetEnvironmentVariable($Name, $Value, 'Process')
        }
    }
    Set-Location -LiteralPath $OriginalLocation
    Remove-Item -LiteralPath $TestRoot -Recurse -Force -ErrorAction SilentlyContinue
}
