# Spent. for Android

Native Kotlin and Jetpack Compose, Android 12 or newer (minSdk 31). Package `in.spentonline.app`.
The app talks to the server in this repository through `/api/v1`. Design notes: [DESIGN.md](DESIGN.md).

## Build

Needs JDK 17 and the Android SDK. Put `sdk.dir` and the Google web client id in `local.properties` (never committed).

```bash
./gradlew assembleDebug          # debug build
./gradlew testDebugUnitTest      # unit and screenshot tests
./gradlew assembleRelease        # signed release build
```

Release signing reads `keystore.properties` (never committed): `storeFile`, `storePassword`, `keyAlias`, `keyPassword`.

## Releasing

Android treats a build as an update only when all three match: the same package id, the same signing key, and a higher `versionCode`.
The signing key is the one whose SHA-256 is in `public/.well-known/assetlinks.json`. Keep it backed up; losing it means installed apps can never update.

1. In `app/build.gradle.kts` raise `versionCode` and `versionName`.
2. `./gradlew assembleRelease`, then rename `app/build/outputs/apk/release/app-release.apk` to **`spent.apk`**.
3. Create a GitHub release tagged `v<versionName>` and attach `spent.apk`. Always use that file name: the download button and the in-app update both use `releases/latest/download/spent.apk`.
4. In `src/lib/app-release.ts` set `versionName`, `versionCode` and `notes` to match, then deploy the server. Installed apps check `/api/app-update` once a day and offer the download.
