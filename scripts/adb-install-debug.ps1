param(
    [string]$ApkPath = "app\build\outputs\apk\debug\app-debug.apk"
)

$ErrorActionPreference = "Stop"
Push-Location $PSScriptRoot\..

Write-Host "Building debug APK..."
.\gradlew.bat assembleDebug

if (-not (Test-Path $ApkPath)) {
    throw "APK not found at $ApkPath after build"
}

adb install -r $ApkPath
Write-Host "Installed com.timeshtamp.app"

Pop-Location
