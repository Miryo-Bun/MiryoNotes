# Building MiryoNotes from a terminal

No Android Studio is required or used. Everything below is command line only.

## Requirements

| Tool | Version used for the 1.2.0 build |
| --- | --- |
| JDK | OpenJDK 17 |
| Android SDK platform | `platforms;android-34` |
| Android build-tools | `build-tools;34.0.0` |
| Gradle | 8.7 (wrapper included: `./gradlew`) |
| Android Gradle Plugin | 8.5.2 |
| Kotlin | 1.9.24 (KSP 1.9.24-1.0.20) |

```bash
export ANDROID_HOME="$HOME/Android/Sdk"      # or ANDROID_SDK_ROOT
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
```

The SDK path can also be written to `local.properties` (`sdk.dir=/path/to/Android/Sdk`); that file is
machine-specific and is not part of the archive.

## Build and test

```bash
./gradlew --no-daemon clean assembleDebug assembleRelease test
```

Artifacts:

- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release.apk`
- test report: `app/build/reports/tests/testDebugUnitTest/index.html`

A convenience script does the same and prints a short summary:

```bash
./scripts/build.sh            # debug + release + tests
./scripts/build.sh debug      # debug only
```

## Release signing

`app/build.gradle.kts` looks for `keystore.properties` next to `settings.gradle.kts`:

```properties
storeFile=release.keystore
storePassword=********
keyAlias=miryonotes
keyPassword=********
```

- If the file exists, the release APK is signed with that key.
- If it does not exist, the release build is signed with the **debug** key so the APK remains
  installable for testing (the build log and this document say so explicitly). Do not publish such an
  APK — provide a real key first.

No keystore, password or private key is included in the distributed archive.

## Verifying the APKs

```bash
BT="$ANDROID_HOME/build-tools/34.0.0"

# version, and that no INTERNET permission is requested
"$BT/aapt2" dump badging app/build/outputs/apk/debug/app-debug.apk | grep -E "^package|uses-permission"

# signature
"$BT/apksigner" verify --print-certs app/build/outputs/apk/release/app-release.apk
```

Expected: `versionCode='3' versionName='1.2.0'`, no `android.permission.INTERNET`, and a valid
signature.

## Tests

```bash
./gradlew test                                             # everything, debug + release variants
./gradlew :app:testDebugUnitTest --tests "org.miryolove.miryonotes.LinkDetectorTest"
```

`--tests` belongs to the variant test task (`:app:testDebugUnitTest`), not to the aggregate `test`
task; Gradle rejects it there.

The suite runs on the JVM (JUnit 4 + Robolectric 4.12.2), so no emulator and no device are needed.
Robolectric renders the real Activity and real Compose UI; Compose UI tests run with
`GraphicsMode.NATIVE`.

Two practical notes for the UI tests:

- A tap on a link is confirmed only after the double-tap window elapses, so tests wait with
  `waitUntil { ... }` instead of asserting immediately.
- The link editor is an in-window panel on purpose. Compose dialogs live in a separate window whose
  frame clock never becomes idle under Robolectric, which makes dialog-based flows untestable
  offline. The panel keeps the same behaviour and stays fully covered by tests.

## Offline / reproducible notes

- No network access is required at runtime; the app has no `INTERNET` permission.
- Gradle needs the Android Gradle Plugin and the AndroidX/Compose artifacts in its cache (or network
  access on the first build).
- `build/`, `.gradle/`, `keystore.properties`, `local.properties` and APK outputs are excluded from
  the source archive; the two APKs ship separately inside `apk/`.
