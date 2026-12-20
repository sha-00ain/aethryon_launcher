# Aethryon Launcher

Free, private Android launcher. No ads, no account, no tracking.

## Build
- Local: `gradle assembleDebug` (JDK 17, Android SDK 35). APK: `app/build/outputs/apk/debug/`
- CI: push to GitHub. `.github/workflows/build.yml` runs unit tests, builds the debug APK and uploads it as an artifact.
- The Gradle wrapper jar is not included. Run `gradle wrapper --gradle-version 8.9` once locally if you want `./gradlew`.

## Status (Milestones 1 + 2, in progress)
See STATUS.md.
