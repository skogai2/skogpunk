# Skogai RPG — Android Arcade Edition

A cyberpunk terminal RPG and hacker trivia arcade rebuilt natively for Android using Kotlin and Jetpack Compose.

## Features
- **Arcade Runner**: Solve command-line trivia, bash scripting one-liners, cron configurations, and cybersecurity contracts.
- **Four Distinct Cabinets**:
  - **Sudo Hero** (Violet): Rise of the root user — automation and permissions triage.
  - **Wi-Fi Wizards** (Magenta): Signal sorcery — ARP scanning, default gateway discovery, and network debugging.
  - **Honkers & Hackers** (Cyan): Operation Skogai — HTTP header inspections and penetration testing.
  - **Skog-Net Syndicate** (Acid Green): City-Forest link — WireGuard encrypted tunneling and base64 packet decryption.
- **Real-Time Crew Simulation**: Local party mode with AI crew hackers (Skogix, Kenji) locking in answers in parallel and competing on the MVP leaderboard.
- **Append-Only Event Store**: Real-time log stream echoing the `events.jsonl` architecture.
- **Retro CRT Aesthetics**: Dynamic neon theme switching, glow plaques, and optional CRT scanlines overlay.
- **Adaptive Launcher Icon**: Custom adaptive cyberpunk terminal badge icon.

## Tech Stack
- Android 16 (API 36)
- Kotlin + Jetpack Compose + Material 3
- Modern MVVM Architecture with Flow and StateFlow
- Custom pixel fonts and retro CRT rendering


## Build an APK

Requirements: JDK 21, Android SDK platform 36, Build Tools 36.0.0, and internet access for the first dependency download. Use Android Studio's SDK Manager to install the SDK packages.

1. Set `JAVA_HOME` to JDK 21.
2. Set `ANDROID_HOME` to your Android SDK directory, or create a local `local.properties` containing `sdk.dir=/absolute/path/to/android-sdk`.
3. Place the Firebase Android configuration at `app/google-services.json`. It must include application ID `com.aistudio.skogrpg.qxvrlt`. Download it from the matching Firebase project's settings; it is intentionally ignored by Git.
4. Run the included wrapper:

```sh
./gradlew :app:assembleDebug
```

On Windows, use `gradlew.bat :app:assembleDebug`.

The installable, debug-signed APK is written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Share with friends

Send `app-debug.apk` to friends with Android 8.0 or newer. They can open it on their phone and allow installation from the app used to open the file. This is a development build for sideloading. Keep using the same machine's debug signing key for compatible updates; a different key requires uninstalling the previous build, which removes local app data.

For a Play Store release, configure a private release signing key separately. `assembleRelease` currently produces an unsigned APK.

Local arcade play uses Room and bundled quests. Google sign-in, Firestore sync, and AI features depend on the Firebase project, enabled services, OAuth configuration, and App Check registration. Building an APK does not verify those services. Register the build's signing certificate with Firebase where required:

```sh
./gradlew :app:signingReport
```

## Validation

```sh
./gradlew :app:assembleDebug :app:compileDebugUnitTestKotlin :app:lintDebug
git diff --check
```

The restored `FirestoreRepositoryRuleTest` is an integration test that requires local Auth and Firestore emulators (ports 9099 and 8085). See `firebase.json` and `FirestoreEmulatorTestBase.kt` before running it; it is not an offline unit test.
