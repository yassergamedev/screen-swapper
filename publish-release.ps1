# Publish GitHub About text + v1.0.0 release with APK
# Requires: gh auth login (run once if needed)

$gh = "C:\Program Files\GitHub CLI\gh.exe"
$repo = "yassergamedev/screen-swapper"
$version = "v1.0.0"
$apk = Join-Path $PSScriptRoot "release\screen-switcher-1.0.0.apk"

if (-not (Test-Path $gh)) {
    Write-Error "GitHub CLI not found. Install from https://cli.github.com/"
    exit 1
}

& $gh auth status 2>&1 | Out-Null
if ($LASTEXITCODE -ne 0) {
    Write-Host "Not logged in. Run: gh auth login"
    exit 1
}

$description = "Swap apps between the top and bottom screens on the AYN Thor. Quick Settings tile, button combos, Shizuku-powered."

& $gh repo edit $repo --description $description --add-topic android --add-topic ayn-thor --add-topic dual-screen --add-topic shizuku
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

if (-not (Test-Path $apk)) {
    Write-Error "APK not found: $apk. Run .\build.ps1 assembleDebug first."
    exit 1
}

$notes = @"
## Screen Switcher 1.0.0

First release for the AYN Thor dual-screen handheld.

### Features
- Quick Settings **Swap Screens** tile
- Button combos (default: **Start + Select**)
- Shizuku-powered display swap without restarting apps
- Swaps only when both screens have a foreground app

See [README](https://github.com/$repo/blob/main/README.md) for setup (Shizuku + accessibility).
"@

& $gh release create $version `
    --repo $repo `
    --title "Screen Switcher 1.0.0" `
    --notes $notes `
    $apk

if ($LASTEXITCODE -eq 0) {
    Write-Host "Done: https://github.com/$repo/releases/tag/$version"
}
