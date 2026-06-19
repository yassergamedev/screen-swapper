## Release checklist

1. Update version in `app/build.gradle.kts` (`versionCode`, `versionName`)
2. Build release or debug APK: `.\build.ps1 assembleDebug`
3. Create a GitHub release and attach `app/build/outputs/apk/debug/app-debug.apk`
4. Update release notes with any setup changes
