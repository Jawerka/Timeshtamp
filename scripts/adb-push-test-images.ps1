$ErrorActionPreference = "Stop"
$dest = "/sdcard/Download/timeshtamp_sample.jpg"
$asset = Join-Path $PSScriptRoot "..\app\src\androidTest\assets\sample.jpg"

if (-not (Test-Path $asset)) {
    Write-Host "Create a JPEG at app\src\androidTest\assets\sample.jpg for share tests."
    exit 1
}

adb push $asset $dest
Write-Host "Pushed to $dest"
