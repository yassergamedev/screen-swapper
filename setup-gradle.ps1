# One-time setup for Windows builds when Gradle HTTPS fails with "Tag mismatch".
# Run: powershell -ExecutionPolicy Bypass -File .\setup-gradle.ps1

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$gradleZip = Join-Path $projectRoot "gradle\gradle-8.7-bin.zip"
$jdkDir = Join-Path $projectRoot ".jdk"
$wrapperProps = Join-Path $projectRoot "gradle\wrapper\gradle-wrapper.properties"
$gradleProps = Join-Path $projectRoot "gradle.properties"
$globalGradleProps = Join-Path $env:USERPROFILE ".gradle\gradle.properties"
$gradleUrl = "https://services.gradle.org/distributions/gradle-8.7-bin.zip"
$jdkUrl = "https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/jdk/hotspot/normal/eclipse"

function Ensure-GradleZip {
    New-Item -ItemType Directory -Force -Path (Split-Path $gradleZip) | Out-Null
    if ((Test-Path $gradleZip) -and (Get-Item $gradleZip).Length -gt 100000000) {
        Write-Host "Gradle zip already present."
        return
    }
    Write-Host "Downloading Gradle 8.7 with curl..."
    curl.exe -fL --retry 3 --retry-delay 2 -o $gradleZip $gradleUrl
    if ($LASTEXITCODE -ne 0) { throw "Failed to download Gradle." }
}

function Ensure-Jdk17 {
    if (Test-Path (Join-Path $jdkDir "bin\java.exe")) {
        Write-Host "JDK 17 already present in .jdk"
        return
    }
    Write-Host "Downloading JDK 17 (Temurin) with curl..."
    $jdkZip = Join-Path $env:TEMP "temurin-jdk17.zip"
    curl.exe -fL -o $jdkZip $jdkUrl
    if ($LASTEXITCODE -ne 0) { throw "Failed to download JDK 17." }
    New-Item -ItemType Directory -Force -Path $jdkDir | Out-Null
    Expand-Archive -Path $jdkZip -DestinationPath $jdkDir -Force
    $inner = Get-ChildItem $jdkDir -Directory | Select-Object -First 1
    if ($inner -and -not (Test-Path (Join-Path $jdkDir "bin"))) {
        Get-ChildItem $inner.FullName | Move-Item -Destination $jdkDir -Force
        Remove-Item $inner.FullName -Force
    }
}

function Write-GlobalGradleProps {
    $jdkPath = ($jdkDir -replace '\\', '\\\\')
    $content = @"
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8 -Djava.net.preferIPv4Stack=true -Dhttps.protocols=TLSv1.2,TLSv1.3
org.gradle.java.home=$jdkPath
org.gradle.daemon=false
org.gradle.parallel=false
systemProp.java.net.preferIPv4Stack=true
systemProp.https.protocols=TLSv1.2,TLSv1.3
systemProp.jdk.tls.client.protocols=TLSv1.2,TLSv1.3
"@
    New-Item -ItemType Directory -Force -Path (Split-Path $globalGradleProps) | Out-Null
    Set-Content -Path $globalGradleProps -Value $content
    Write-Host "Wrote global Gradle settings to $globalGradleProps"
}

Ensure-GradleZip
Ensure-Jdk17
Write-GlobalGradleProps

$zipPath = ($gradleZip -replace '\\', '/')
$wrapper = Get-Content $wrapperProps -Raw
$wrapper = $wrapper -replace 'distributionUrl=.*', "distributionUrl=file:/$zipPath"
$wrapper = $wrapper -replace 'validateDistributionUrl=.*', 'validateDistributionUrl=false'
Set-Content -Path $wrapperProps -Value $wrapper -NoNewline

Write-Host ""
Write-Host "Stopping old Gradle daemons..."
Set-Location $projectRoot
if (Test-Path ".\gradlew.bat") { .\gradlew.bat --stop | Out-Null }

Write-Host "Prefetching dependencies with curl..."
& (Join-Path $projectRoot "prefetch-dependencies.ps1")

Write-Host ""
Write-Host "Setup complete."
Write-Host "  1. Close Android Studio completely"
Write-Host "  2. Run: .\build.ps1"
Write-Host "  3. Reopen Android Studio and sync"
Write-Host ""
Write-Host "In Android Studio, set Gradle JDK to:"
Write-Host "  $jdkDir"
