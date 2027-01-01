# Build

Requirements: JDK 17, Android SDK platform 35, Gradle 8.9 (the wrapper jar is not committed; run `gradle wrapper --gradle-version 8.9` once to create `./gradlew`).

```
gradle testDebugUnitTest      # unit tests for every module
gradle assembleDebug          # debug APK
gradle assembleRelease        # release APK (unsigned unless signing is configured)
gradle bundleRelease          # release AAB
```
Instrumentation tests (`app/src/androidTest`) need a device or emulator: `gradle connectedDebugAndroidTest`.

CI: `ci.yml` builds the debug APK and runs unit tests on every push (one workflow, one run), prints a copy-ready error summary on failure and uploads the APK, full log and test reports. `release.yml` builds the release APK/AAB on `v*` tags. A failing step prints the Gradle stack trace in the log.

Instrumented tests: `gradle connectedDebugAndroidTest` (device/emulator). `.github/workflows/instrumented.yml` runs them on emulators for API 26, 29, 33 and 34 (manual trigger and weekly). Room schemas are exported to `core/database/schemas` on build: commit them so future migrations can be tested.
