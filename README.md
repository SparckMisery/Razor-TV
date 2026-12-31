# Razor TV — Android source v0.6

## Project
- Application ID: `mx.razortv.app`
- Version: `0.6` (versionCode `6`)
- Kotlin + Jetpack Compose + Material 3
- Minimum Android: 7.0 (API 24)
- Compile/target SDK: 35

## Build
The GitHub Actions workflow in `.github/workflows/build-apk.yml` builds a debug APK on pushes to `main` and when manually dispatched. Download the APK from the workflow run's Artifacts section.

The workflow uses JDK 17, Android SDK 35, and Gradle 8.9. A local build can be run with Gradle 8.9 and an Android SDK installation:

```bash
gradle :app:assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Current scope and limitations
- Includes the Razor TV dark interface, navigation, sample catalog cards, search, detail screens, and persistent favorites.
- The catalog at `app/src/main/assets/catalog.json` is intentionally empty. No channels, films, series, anime, or streaming URLs are bundled.
- The player is not implemented yet. Media3 dependencies are present but do not constitute a working player.
- Only add public sources that are functional and authorized for distribution in Mexico.
- The workflow produces a debug APK, not a release-signed APK. Do not distribute it as a production-signed build.
