# Prefetch Gradle dependencies with curl (bypasses Java SSL "Tag mismatch" errors).
# Run after setup-gradle.ps1 if Android Studio sync still fails.

$ErrorActionPreference = "Stop"

function Cache-MavenJar {
    param(
        [string]$Group,
        [string]$Artifact,
        [string]$Version,
        [string]$BaseUrl = "https://repo.maven.apache.org/maven2"
    )

    $groupPath = $Group -replace '\.', '/'
    $url = "$BaseUrl/$groupPath/$Artifact/$Version/$Artifact-$Version.jar"
    $temp = Join-Path $env:TEMP "$Artifact-$Version.jar"

    Write-Host "Downloading $Artifact-$Version..."
    curl.exe -fL --retry 3 -o $temp $url
    if ($LASTEXITCODE -ne 0) {
        Write-Warning "Failed: $url"
        return
    }

    $sha1 = (Get-FileHash $temp -Algorithm SHA1).Hash.ToLower()
    $dest = Join-Path $env:USERPROFILE ".gradle\caches\modules-2\files-2.1\$Group\$Artifact\$Version\$sha1"
    New-Item -ItemType Directory -Force -Path $dest | Out-Null
    Copy-Item $temp (Join-Path $dest "$Artifact-$Version.jar") -Force
    Write-Host "  cached ($sha1)"
}

function Cache-GoogleJar {
    param(
        [string]$Group,
        [string]$Artifact,
        [string]$Version
    )

    $groupPath = $Group -replace '\.', '/'
    $url = "https://dl.google.com/dl/android/maven2/$groupPath/$Artifact/$Version/$Artifact-$Version.jar"
    $temp = Join-Path $env:TEMP "$Artifact-$Version.jar"

    Write-Host "Downloading $Artifact-$Version..."
    curl.exe -fL --retry 3 -o $temp $url
    if ($LASTEXITCODE -ne 0) {
        Write-Warning "Failed: $url"
        return
    }

    $sha1 = (Get-FileHash $temp -Algorithm SHA1).Hash.ToLower()
    $dest = Join-Path $env:USERPROFILE ".gradle\caches\modules-2\files-2.1\$Group\$Artifact\$Version\$sha1"
    New-Item -ItemType Directory -Force -Path $dest | Out-Null
    Copy-Item $temp (Join-Path $dest "$Artifact-$Version.jar") -Force
    Write-Host "  cached ($sha1)"
}

Write-Host "Prefetching common Android Gradle Plugin dependencies..."
Cache-GoogleJar "com.android.tools.build" "bundletool" "1.16.0"
Cache-GoogleJar "com.android.tools.build" "gradle" "8.5.2"
Cache-GoogleJar "com.android.tools.build" "builder" "8.5.2"
Cache-MavenJar "org.jetbrains.kotlin" "kotlin-gradle-plugin" "1.9.24"
Cache-MavenJar "org.jetbrains.kotlin" "kotlin-compiler-embeddable" "1.9.24"
Cache-MavenJar "org.jetbrains.kotlin" "kotlin-reflect" "1.9.24"
Cache-MavenJar "com.google.guava" "guava" "32.0.1-jre"
Cache-MavenJar "org.bouncycastle" "bcprov-jdk18on" "1.77"

Write-Host ""
Write-Host "Done. Now run: .\build.ps1"
Write-Host "Or sync in Android Studio (close and reopen it first)."
