param(
    [string]$ApkPath = "app\build\outputs\apk\debug\app-debug.apk"
)

$ErrorActionPreference = "Stop"
Push-Location $PSScriptRoot\..

if (-not (Test-Path $ApkPath)) {
    Write-Host "APK not found. Building..."
    .\gradlew.bat assembleDebug
}

adb install -r $ApkPath
Write-Host "Installed com.timeshtamp.app"

Pop-Location
