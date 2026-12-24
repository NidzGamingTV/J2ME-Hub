# J2ME Hub

**Trial 1.0 — Standalone Android foundation**  
Package: `com.trg.j2mehub`

J2ME Hub is a new Android application focused on organizing 50+ saved J2ME game account profiles and coordinating multiple game sessions.

## Confirmed product requirements

- 50+ saved account profiles.
- Hybrid multi-session architecture: saved profiles are unlimited; simultaneous live sessions are bounded by tested device and emulator capacity.
- Instant tab switching for sessions the engine can safely keep alive.
- Basic automation target: reconnect, resume, and auto-login only where the game and emulator expose reliable hooks.
- Modern minimalist dark interface.

## Implemented in Trial 1.0

- Standalone native Android project using Java and Gradle.
- Local SQLite account profile storage.
- Create, list, and remove profiles.
- Attach a JAR file to a specific profile using Android's Storage Access Framework.
- Explicit emulator-engine bridge boundary. The app does not pretend that game execution is already available.
- JVM unit tests and GitHub Actions build workflow.

## Not yet implemented

- Emulator engine integration and MIDlet launch.
- Live sessions, instant switching, and background runtime.
- Per-account runtime isolation for MIDlet lifecycle, class loading/static state, RMS/RecordStore, configuration, resources, display, and input.
- Reconnect, resume, and auto-login automation.
- A measured simultaneous-session capacity or device-tested APK.

No claim is made that 50+ sessions can run simultaneously. The saved-profile count and live-session count are separate.

## Project separation

J2ME Hub is its own application and codebase. It is not based on J2ME ARMAGEDDON or RoleDeck. No code, patches, workflows, branding, or build history from those apps are included. The J2ME Loader upstream repository may be evaluated as a separate open-source engine option; no source files from it are included in this trial.

## Build

Requirements: JDK 17+, Android SDK Platform 37, Build Tools 36.0.0, and Gradle 9.6.0.

```bash
gradle --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Debug APK: `app/build/outputs/apk/debug/`.

## Repository workflow

The `Android CI` workflow runs on pushes, pull requests, and manual dispatch. Successful builds upload the debug APK as a GitHub Actions artifact.
