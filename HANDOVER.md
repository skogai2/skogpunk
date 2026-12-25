# Android build handover

The current application is native Android (Kotlin and Jetpack Compose), with source in `app/`. The HTML and CSS in `design/` are reference material. Start with `README.md` for build and APK sharing instructions.

## Build recovery

The root `.gitignore` previously ignored every directory named `data`, including Kotlin source packages. The missing application data layer and Firestore tests were recovered from the local Android export dated 2026-11-11. `/data/` now ignores only root-level local data.

The project includes a Gradle 9.3.1 wrapper. Debug builds use Android's generated debug signing key rather than a missing root `debug.keystore`. Release builds need separate signing configuration before distribution.

`app/google-services.json` is local and ignored. It was recovered from the same export for this machine; new checkouts must supply their own matching Firebase configuration. Keep signing keys and machine-specific SDK paths out of Git.

## Local toolchain

This recovery used JDK 21 at `/tmp/skogpunk-tools/jdk`, SDK 36 at `/tmp/skogpunk-tools/android-sdk`, and Gradle's cache at `/tmp/skogpunk-gradle-home`. The ignored `local.properties` points to that SDK. These temporary directories may be removed by the operating system; install a persistent JDK/SDK and update the local path for ongoing development.

```sh
JAVA_HOME=/tmp/skogpunk-tools/jdk GRADLE_USER_HOME=/tmp/skogpunk-gradle-home ./gradlew :app:assembleDebug :app:compileDebugUnitTestKotlin :app:lintDebug
```

## Verification observed on 2026-11-13

A single clean invocation of `clean :app:assembleDebug :app:compileDebugUnitTestKotlin :app:lintDebug` completed successfully. Android lint reported zero errors and 48 warnings. `apksigner verify --verbose` passed for the resulting debug APK with APK Signature Scheme v2. `sh -n gradlew` and `git diff --check` passed. No device install, gameplay test, online-service test, or Firestore emulator test was performed.
