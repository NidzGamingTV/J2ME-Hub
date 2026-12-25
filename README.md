# J2ME Hub

## Current feature-suite build: Trial 1.8.9

Trial 1.8.9 continues Trial 1.8.8's compact portrait-first account manager and Trial 1.8.7's lazy tab restoration. It fixes the high-cost tab-switch path: the Hub now dispatches render-setting changes only to the worker leaving or entering the foreground, skips duplicate state updates, avoids repeated pause broadcasts, uses a 15 FPS background render cap, ignores stale worker settings commands by monotonic revision, and reuses existing tab-strip views rather than recreating every tab on refresh. Embedded workers no longer request Activity orientation changes that can rotate the shared Hub task or trigger other sessions to relayout. The tab strip and Accounts/Minimize control are combined into one compact row in the dedicated game screen; the account manager hides background tab controls until a game is opened, increasing portrait game viewport and keeping the manager uncluttered. The first screen is a simple account list with account count, open-tab/worker counters, compact Setup, Memory, Proxy, Add and Delete actions, selection checkboxes for bulk profile removal, and compact per-account Proxy/Open/Close controls, with advanced actions from the account title. Only the account list is inflated at cold start; Game Vault and Memory/Tools pages are lazily built on first visit to reduce startup work and memory use. Setup opens Game Vault; Memory opens Tools and storage diagnostics. Maximizing a game keeps the horizontal tab strip and game surface, while minimizing returns to the account list without closing workers. The Hub launcher and embedded worker Activities share the Hub's portrait orientation so switching tabs cannot rotate the single Hub task. The per-profile orientation preference remains stored, but it does not request a separate Activity orientation while embedded; game viewport orientation behavior still needs physical-device validation.

### Implemented in this feature suite

- Portrait-first account manager uses a compact toolbar and account rows. Setup opens Game Vault, Memory opens Tools/diagnostics, Add creates a profile, Delete removes selected profiles, and Proxy is visibly present but reports that proxy routing is not implemented. Only the selected tab owns a full-size visible game surface. Inactive tab displays are detached/hidden to avoid allocating one full-screen graphics buffer per background account, while their isolated worker processes remain alive where Android permits. The account manager hides the tab strip while games are in the background. Opening a profile row enters the dedicated game screen with a horizontal tab strip; minimizing returns to the clean account list without closing the worker processes.
- Compact profile cards put launch first and group advanced actions such as game settings, backups, macros, reminders and removal in one Manage profile menu.
- One Hub launcher task with up to 32 configured isolated J2ME worker processes and embedded game tabs. Each worker is allocated on demand; unused worker processes do not run. Trial 1.8.7 restores tab metadata without eagerly rebuilding every game surface and starts/reattaches only the tab explicitly opened by the user.
- Central Game Vault stores validated, SHA-256-deduplicated source JARs and one-time converted J2ME game files. New profiles choose a ready converted game from the Vault. Workers load the immutable converted Vault directory directly; only profile-specific configuration and RMS/data folders are created under each profile session root. A reusable DEX cache is isolated by profile and Vault-game SHA-256, so one worker does not clear another worker's cache.
- Unlimited saved profile library with a 32-process isolated worker pool. No adaptive RAM, battery-saver, thermal or manual app-side concurrency cap is applied. Foreground FPS follows the profile setting; background rendering is capped at 15 FPS to reduce aggregate draw work while MIDlet threads remain unpaused by tab switching.
- Search saved profiles by account name, game title, IGN or group. Combine search with the group filter and sort by recently added, account name, game title or group; pagination remains at 20 cards per page.
- Paginated profile cards, account groups/filtering, per-profile FPS/render scale/keypad opacity/orientation/keep-awake settings, and Android key remapping.
- Per-session pause/resume, resume-all, emergency-stop-all, recovery registry, worker generation guards, and clean worker shutdown.
- Full profile ZIP backup/restore containing metadata, private JAR, profile settings, saved macros, and the profile's whole session directory. Restore validates archive paths, JAR integrity and recorded SHA-256.
- Safe Game Vault maintenance removes only stale temporary import/metadata fragments. Valid source JARs and converted Vault games are retained until explicit deletion; assigned games and any unassigned Vault entry are protected while workers are still reserved.
- Per-profile key macro recording/playback for Android key events delivered to the worker Activity.
- Scheduled launch reminders that notify the user and open the Hub when tapped.
- A diagnostics report for device memory, thermal/battery-saver state, worker slots, per-profile uptime, crash/recovery history, saved profiles and storage use.

### Compatibility and honest limitations

- Embedded multi-session game hosting requires Android 11 (API 30) or newer. Older Android versions can open the profile/library UI but cannot launch embedded sessions with this architecture.
- Thirty-two is the configured worker-process maximum; it is an Android manifest/process architecture ceiling, not a promise that a device can sustain 32 games. The app does not automatically lower the pool based on RAM, battery saver or thermal status. Android may still terminate worker processes or the Hub under severe memory/thermal pressure, so practical concurrency must be measured on the target device. After a cold Hub restart, restored tabs are dormant until selected; a worker that survives while the Hub is minimized can continue in its isolated process.
- Macro recording captures Android key events that reach the worker Activity. Touches generated internally by a game's virtual keyboard may not be captured by every game/keyboard configuration.
- Scheduled launch is a reminder; Android requires the user to tap the notification before a game is brought to the foreground.
- The sound-enabled preference is stored per profile but is not yet applied through the pinned engine's audio mixer. CPU core count is inspected, but live CPU utilization and per-worker RAM attribution are not measured. Scheduled reminders use Android's inexact idle-safe alarm and are cleared if the device reboots. No automatic game-specific network reconnect or auto-login is claimed; macros can replay recorded key procedures where compatible. Key macros record Android Activity key events; in-game virtual-keyboard touch events may not be captured.
- Older profiles containing a source JAR from before the central conversion catalog are converted once when first launched; future profiles can reuse the resulting Vault entry. Converted application assets are shared read-only from the private Game Vault. Emulator settings, shader/soundbank paths, RMS/data and the optimized DEX cache remain profile-specific. Actual launch-time improvement and runtime isolation still require physical-device testing.
- A successful CI build proves automated tests, lint, and APK assembly only. Device tests are listed separately in docs/qa/TRIAL_1_8_4_GAME_VAULT_PRECONVERSION.md.

Trial 1.8.9 uses package suffix `.trial189` for side-by-side installation. Keep Trial 1.8.8 and 1.8.7 installed as comparison builds until the new UI and session behavior have been tested on-device. Keep the confirmed working Trial 1.3.0 APK installed until the new build is validated on the device.

## Implemented in Trial 1.0

- Standalone native Android project using Java and Gradle.
- Local SQLite account profile storage.
- Create, list, and remove profiles.
- Import a JAR into the central Game Vault using Android's Storage Access Framework; profiles reference a selected Vault game.
- Pinned J2ME Loader engine candidate is wired as the Android app module through a repeatable build overlay.
- Profiles select a converted Game Vault entry and launch it through an isolated Android worker process. The JAR is not converted again at profile launch.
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

Requirements: JDK 21, Android SDK Platform 37.0, Build Tools 36.0.0, NDK 29.0.14206865, Python 3, and Gradle 9.6.0.

```bash
git submodule update --init --recursive
python3 tools/prepare_engine_hub_build.py
gradle --no-daemon :app:testOpenDebugUnitTest :app:lintOpenDebug :app:assembleOpenDebug
```

Debug APK: `app/build/outputs/apk/debug/`.

## Engine candidate (Trial 1.1)

The upstream J2ME Loader source is pinned as a Git submodule at `engine/J2ME-Loader`, commit `4c6da8438d9226973820b3de902f35efc225d952`. The `J2ME Engine Candidate CI` workflow checks its independent build. That candidate APK is not the J2ME Hub app and does not prove multi-session support.

## Repository workflow

The `Android CI` workflow runs on pushes, pull requests, and manual dispatch. Successful builds upload the debug APK as a GitHub Actions artifact.
