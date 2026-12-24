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
- Pinned J2ME Loader engine candidate is wired as the Android app module through a repeatable build overlay.
- Profile cards can prepare a private JAR installation and launch a game through one of two isolated Android process lanes.
- Session lanes are persisted and reconciled against running Android processes.

## Trial 1.1 progress

- The Trial 1.1 debug APK uses package ID `com.trg.j2mehub.trial11` so it can be installed alongside Trial 1.0 without overwriting its app data. A selected JAR is copied into app-private `files/game-vault/` storage after archive validation.
- The Game Vault computes SHA-256 and deduplicates identical JAR contents.
- Account database schema v2 adds hash, private path, display filename, and byte size while preserving existing profile records and external JAR URI fields.
- A two-lane reservation allocator and JVM tests are added. This only reserves future process slots; it does not launch or run MIDlets.
- A pinned J2ME Loader source submodule and a separate engine-baseline workflow are present. The engine build has not yet passed.
- JVM unit tests and GitHub Actions build workflow.

## Not yet implemented

- Two-account simultaneous runtime stability and cross-profile isolation still require physical-device tests.
- Verified instant switching and background runtime continuity still require physical-device tests.
- Per-account runtime isolation for MIDlet lifecycle, class loading/static state, RMS/RecordStore, configuration, resources, display, and input.
- Reconnect, resume, and auto-login automation.
- A measured simultaneous-session capacity or device-tested APK.

No claim is made that 50+ sessions can run simultaneously. The saved-profile count and live-session count are separate.

## Project separation

J2ME Hub is its own application and codebase. It is not based on J2ME ARMAGEDDON or RoleDeck. No code, patches, workflows, branding, or build history from those apps are included. A separately pinned J2ME Loader upstream submodule is used as an engine candidate in Trial 1.1. It is not yet integrated into the J2ME Hub application; see `docs/ENGINE_INTEGRATION_SPIKE.md`. No code, patches, workflows, branding, or build history from J2ME ARMAGEDDON or RoleDeck are included.

## Build

Requirements: JDK 17+, Android SDK Platform 36, Build Tools 36.0.0, and Gradle 9.6.0.

```bash
gradle --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Debug APK: `app/build/outputs/apk/debug/`.

## Engine candidate (Trial 1.1)

The upstream J2ME Loader source is pinned as a Git submodule at `engine/J2ME-Loader`, commit `4c6da8438d9226973820b3de902f35efc225d952`. The `J2ME Engine Candidate CI` workflow checks its independent build. That candidate APK is not the J2ME Hub app and does not prove multi-session support.

## Repository workflow

The `Android CI` workflow runs on pushes, pull requests, and manual dispatch. Successful builds upload the debug APK as a GitHub Actions artifact.
