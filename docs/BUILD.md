# Build

Requirements: JDK 17, Android SDK platform 35, Gradle 8.9 (the wrapper jar is not committed; run `gradle wrapper --gradle-version 8.9` once to create `./gradlew`).

```
gradle testDebugUnitTest      # unit tests for every module
gradle assembleDebug          # debug APK
gradle assembleRelease        # release APK (unsigned unless signing is configured)
gradle bundleRelease          # release AAB
```
Instrumentation tests (`app/src/androidTest`) need a device or emulator: `gradle connectedDebugAndroidTest`.

CI: `build.yml` runs unit tests and builds the debug APK on every push and pull request and uploads the APK and test reports. `release.yml` builds the release APK/AAB on `v*` tags. A failing step prints the Gradle stack trace in the log.
