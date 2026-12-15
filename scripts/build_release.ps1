$ErrorActionPreference = 'Stop'
$Root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
Set-Location $Root

$Sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { $env:ANDROID_SDK_ROOT }
if (-not $Sdk) { throw 'Set ANDROID_HOME or ANDROID_SDK_ROOT.' }
foreach ($Name in @('ANDROID_KEYSTORE_PATH', 'KEYSTORE_PASSWORD', 'KEY_ALIAS', 'KEY_PASSWORD')) {
    if ([string]::IsNullOrEmpty([Environment]::GetEnvironmentVariable($Name))) {
        throw "Set $Name in the environment."
    }
}
$KeystorePath = [Environment]::GetEnvironmentVariable('ANDROID_KEYSTORE_PATH')
if (-not (Test-Path -LiteralPath $KeystorePath -PathType Leaf)) {
    throw "Release keystore not found: $KeystorePath"
}

& "$Root\gradlew.bat" --no-daemon :app:assembleRelease
if ($LASTEXITCODE -ne 0) { throw 'Gradle release build failed.' }
$Source = Get-ChildItem "$Root\app\build\outputs\apk\release\*.apk" | Select-Object -First 1
if (-not $Source) { throw 'Release APK not found.' }
$BuildTools = Get-ChildItem "$Sdk\build-tools" -Directory | Sort-Object { [version]$_.Name } -Descending | Select-Object -First 1
if (-not $BuildTools) { throw 'Android build-tools not found.' }
$OutDir = Join-Path $Root 'dist'
New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
$Aligned = Join-Path $env:TEMP 'tg-cloud-aligned.apk'
$Output = Join-Path $OutDir 'telegram-cloud-drive-arm64-v8a-release.apk'
& "$($BuildTools.FullName)\zipalign.exe" -P 16 -f 4 $Source.FullName $Aligned
if ($LASTEXITCODE -ne 0) { throw 'zipalign failed.' }
& "$($BuildTools.FullName)\apksigner.bat" sign --ks $KeystorePath `
    --ks-pass "env:KEYSTORE_PASSWORD" --ks-key-alias $env:KEY_ALIAS `
    --key-pass "env:KEY_PASSWORD" --out $Output $Aligned
if ($LASTEXITCODE -ne 0) { throw 'apksigner sign failed.' }
& "$($BuildTools.FullName)\zipalign.exe" -c -P 16 -v 4 $Output
if ($LASTEXITCODE -ne 0) { throw 'zipalign verification failed.' }
& "$($BuildTools.FullName)\apksigner.bat" verify --verbose $Output
if ($LASTEXITCODE -ne 0) { throw 'apksigner verification failed.' }
Add-Type -AssemblyName System.IO.Compression.FileSystem
$Archive = [System.IO.Compression.ZipFile]::OpenRead($Output)
try {
    $Entries = @($Archive.Entries | ForEach-Object { $_.FullName } | Where-Object { $_ -match '^lib/' })
} finally {
    $Archive.Dispose()
}
$Invalid = $Entries | Where-Object { $_ -notmatch '^lib/arm64-v8a/[^/]+\.so$' }
if ($Invalid) { throw "APK contains non-arm64 native libraries: $($Invalid -join ', ')" }
$Hash = (Get-FileHash $Output -Algorithm SHA256).Hash.ToLowerInvariant()
"$Hash  $(Split-Path $Output -Leaf)" | Set-Content (Join-Path $OutDir 'SHA256SUMS')
Write-Output "APK: $Output ($((Get-Item $Output).Length) bytes)"
Remove-Item $Aligned -Force
