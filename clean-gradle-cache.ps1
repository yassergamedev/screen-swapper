# Fix corrupted Gradle cache errors like:
#   Could not read workspace metadata from ...\transforms-4\...\metadata.bin
#
# Close Android Studio first, then run:
#   powershell -ExecutionPolicy Bypass -File .\clean-gradle-cache.ps1

$ErrorActionPreference = "SilentlyContinue"
$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path

Write-Host "Stopping Gradle daemons..."
Set-Location $projectRoot
if (Test-Path ".\gradlew.bat") {
    .\gradlew.bat --stop | Out-Null
}

Write-Host "Removing corrupted caches..."
$toRemove = @(
    "$env:USERPROFILE\.gradle\caches\transforms-4",
    "$env:USERPROFILE\.gradle\caches\transforms-3",
    "$env:USERPROFILE\.gradle\daemon",
    "$projectRoot\app\build",
    "$projectRoot\build",
    "$projectRoot\.gradle"
)

foreach ($path in $toRemove) {
    if (Test-Path $path) {
        Remove-Item -Recurse -Force $path
        Write-Host "  removed $path"
    }
}

Write-Host ""
Write-Host "Done. Reopen Android Studio and sync/build again."
Write-Host "Or run: .\build.ps1"
