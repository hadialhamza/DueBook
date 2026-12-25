param(
    [switch]$Clean
)

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

Write-Host "=== DueBook Local Release APK Build ===" -ForegroundColor Cyan

# 1. Environment checks
if (-not $env:JAVA_HOME -or -not (Test-Path "$env:JAVA_HOME\bin\java.exe")) {
    throw "JAVA_HOME is not set or invalid. Install JDK 17+ and set JAVA_HOME."
}
if (-not $env:ANDROID_HOME -or -not (Test-Path $env:ANDROID_HOME)) {
    throw "ANDROID_HOME is not set or invalid."
}
if (-not (Test-Path ".\gradlew.bat")) {
    throw "gradlew.bat is missing in project root."
}
if (-not (Test-Path ".\local.properties")) {
    $escapedSdk = $env:ANDROID_HOME.Replace("\", "\\").Replace(":", "\:")
    "sdk.dir=$escapedSdk" | Set-Content -Path ".\local.properties" -Encoding ASCII
    Write-Host "Created local.properties" -ForegroundColor DarkGray
}

# 2. Load signing settings from keystore.properties or prompt securely for this run
$props = @{}
if (Test-Path ".\keystore.properties") {
    Get-Content ".\keystore.properties" | ForEach-Object {
        $line = $_.Trim()
        if ($line -and -not $line.StartsWith("#") -and $line.Contains("=")) {
            $idx = $line.IndexOf("=")
            $k = $line.Substring(0, $idx).Trim()
            $v = $line.Substring($idx + 1).Trim()
            $props[$k] = $v
        }
    }
}

$keystorePath = if ($env:KEYSTORE_PATH) { $env:KEYSTORE_PATH } elseif ($props["storeFile"]) { $props["storeFile"] } else { "my-upload-key.jks" }
if (-not (Test-Path $keystorePath)) {
    throw "Release keystore not found at: $keystorePath"
}

$hasEnvPasswords = [bool]$env:STORE_PASSWORD -and [bool]$env:KEY_PASSWORD
$hasPropPasswords = ($props["storePassword"] -and $props["storePassword"] -ne "CHANGE_ME") -and
                    ($props["keyPassword"] -and $props["keyPassword"] -ne "CHANGE_ME")

if (-not $hasEnvPasswords -and -not $hasPropPasswords) {
    Write-Host "No signing password found in keystore.properties or env vars." -ForegroundColor Yellow
    $secStore = Read-Host "Enter keystore storePassword (hidden)" -AsSecureString
    $secKey = Read-Host "Enter keyPassword (hidden, press Enter if same as storePassword)" -AsSecureString

    $bstrStore = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($secStore)
    $storePass = [System.Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstrStore)
    [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstrStore)

    $bstrKey = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($secKey)
    $keyPass = [System.Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstrKey)
    [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstrKey)

    if (-not $keyPass) { $keyPass = $storePass }

    $env:STORE_PASSWORD = $storePass
    $env:KEY_PASSWORD = $keyPass
}

# 3. Build Release APK
$tasks = @()
if ($Clean) { $tasks += ":app:clean" }
$tasks += ":app:assembleRelease"

Write-Host "Running: .\gradlew.bat $($tasks -join ' ')" -ForegroundColor Cyan
& .\gradlew.bat @tasks
if ($LASTEXITCODE -ne 0) {
    throw "Gradle build failed with exit code $LASTEXITCODE."
}

# 4. Copy & verify output APK
$apkSource = ".\app\build\outputs\apk\release\app-release.apk"
if (-not (Test-Path $apkSource)) {
    throw "Expected APK not found at $apkSource"
}
$apkDest = ".\DueBook-release.apk"
Copy-Item -Path $apkSource -Destination $apkDest -Force

$sizeMb = [math]::Round((Get-Item $apkDest).Length / 1MB, 2)
Write-Host ""
Write-Host "Build succeeded: $apkDest ($sizeMb MB)" -ForegroundColor Green

# 5. Print signing certificate SHA-1 for Google Cloud OAuth setup
$buildTools = Get-ChildItem "$env:ANDROID_HOME\build-tools" -Directory | Sort-Object Name -Descending | Select-Object -First 1
$apksigner = Join-Path $buildTools.FullName "apksigner.bat"
if (Test-Path $apksigner) {
    Write-Host "`n--- APK Signature (for Google Cloud OAuth Android Client) ---" -ForegroundColor Cyan
    Write-Host "Package Name: com.duebook.app"
    $certOutput = & $apksigner verify --print-certs $apkDest 2>&1
    $certOutput | Select-String -Pattern "Signer|SHA-1|SHA-256" | ForEach-Object { Write-Host $_ }
}
