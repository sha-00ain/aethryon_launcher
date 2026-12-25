# Aethryon Launcher

A free, private, customizable Android launcher. No ads, no subscriptions, no account, no tracking.
Package `com.aethryon.launcher` · minSdk 26 (Android 8) · Kotlin · Jetpack Compose · Room · DataStore · Hilt.

## Features
Four layouts on one shared workspace (Minimal, Classic, Smart, Hybrid) · full app drawer with categories and sorting ·
universal search with calculator · configurable gestures and shortcuts · real widget hosting with stacks and a widget panel ·
notification dots · quick panel and dashboard · themes, fonts, icon shapes and icon packs · animation controls ·
local usage suggestions · weather/calendar (optional) · profiles · encrypted backup and restore · privacy dashboard.
See [docs/FEATURES.md](docs/FEATURES.md).

## Build
```
gradle assembleDebug          # app/build/outputs/apk/debug/
gradle testDebugUnitTest
gradle assembleRelease bundleRelease   # see docs/SIGNING.md
```
JDK 17, Android SDK 35. CI: `.github/workflows/build.yml` (every push and PR) and `release.yml` (tags). Details: [docs/BUILD.md](docs/BUILD.md).

## Documentation
[Architecture](docs/ARCHITECTURE.md) · [Features](docs/FEATURES.md) · [Build](docs/BUILD.md) · [Signing](docs/SIGNING.md) ·
[Permissions](docs/PERMISSIONS.md) · [Backup and restore](docs/BACKUP.md) · [Troubleshooting](docs/TROUBLESHOOTING.md) ·
[Compatibility](docs/COMPATIBILITY.md) · [Security](docs/SECURITY.md) · [Accessibility](docs/ACCESSIBILITY.md) · [Changelog](CHANGELOG.md) · [Release notes](RELEASE_NOTES.md) ·
[Third-party notices](THIRD_PARTY_NOTICES.md) · [Status and known gaps](STATUS.md)

## License
MIT, see [LICENSE](LICENSE). Third-party components keep their own licenses.
