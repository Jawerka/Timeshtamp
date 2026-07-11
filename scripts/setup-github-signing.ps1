# Generate a release keystore and upload signing secrets to GitHub.
# Run once per repo; back up the keystore file outside the repository.
param(
    [string]$KeystoreDir = "$env:USERPROFILE\.timeshtamp",
    [string]$Repo = "Jawerka/Timeshtamp"
)

$ErrorActionPreference = "Stop"
New-Item -ItemType Directory -Force -Path $KeystoreDir | Out-Null

$keystorePath = Join-Path $KeystoreDir "timeshtamp-release.keystore"
$alias = "timeshtamp"
$storePass = -join ((48..57) + (65..90) + (97..122) | Get-Random -Count 24 | ForEach-Object { [char]$_ })
$keyPass = $storePass
$credsPath = Join-Path $KeystoreDir "signing-credentials.txt"

if (Test-Path $keystorePath) {
    Write-Error "Keystore already exists at $keystorePath. Remove it first or pick another directory."
}

$keytool = Get-Command keytool -ErrorAction SilentlyContinue
if (-not $keytool) {
    Write-Error "keytool not found. Install JDK 17+ and ensure keytool is on PATH."
}

& keytool -genkeypair -v `
    -storetype PKCS12 `
    -keystore $keystorePath `
    -alias $alias `
    -keyalg RSA `
    -keysize 2048 `
    -validity 10000 `
    -storepass $storePass `
    -keypass $keyPass `
    -dname "CN=Timeshtamp, OU=Mobile, O=Timeshtamp, L=Unknown, ST=Unknown, C=RU"

$base64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes($keystorePath))

gh secret set ANDROID_KEYSTORE_BASE64 --repo $Repo --body $base64
gh secret set ANDROID_KEYSTORE_PASSWORD --repo $Repo --body $storePass
gh secret set ANDROID_KEY_ALIAS --repo $Repo --body $alias
gh secret set ANDROID_KEY_PASSWORD --repo $Repo --body $keyPass

@"
Timeshtamp release signing credentials
Generated: $(Get-Date -Format o)
Keystore: $keystorePath
Alias: $alias
Store password: $storePass
Key password: $keyPass

Back up $keystorePath securely. GitHub Actions uses the uploaded secrets.
"@ | Set-Content -Path $credsPath -Encoding UTF8

Write-Host "Keystore: $keystorePath"
Write-Host "Credentials saved to: $credsPath"
Write-Host "GitHub secrets ANDROID_KEYSTORE_* configured for $Repo"
