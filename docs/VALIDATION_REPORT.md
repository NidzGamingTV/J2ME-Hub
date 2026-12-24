# Trial 1.0 — Validation Report

Date: 2026-12-24

## Passed — GitHub Actions run #16

- Run: https://github.com/NidzGamingTV/J2ME-Hub/actions/runs/51533029774
- Commit: `f1b9aea161670249e9da068b9f6907087e083cf6`
- JDK 17 setup: passed.
- Android SDK Platform 36 and Build Tools 36.0.0 installation: passed.
- Gradle 9.6.0 setup: passed.
- `:app:testDebugUnitTest`: passed.
- `:app:lintDebug`: passed.
- `:app:assembleDebug`: passed.
- Debug APK artifact `J2ME-Hub-Trial-1.0-debug` uploaded by the workflow.

## Passed locally

- ZIP integrity check of the generated APK artifact.
- APK file recognized as an Android package; archive integrity check passed.
- Java-only profile model and validation rules compile with JDK 21.
- Direct smoke checks pass: valid profile accepted, blank name/game rejected, whitespace trimmed, and null normalized safely.
- Android manifest/resource XML files parse.
- Android CI workflow YAML parses.

## User device confirmation

- User installed and opened the Trial 1.0 APK.
- Screenshot shows three saved profiles in the Account Library.
- Each of the three displayed profiles shows the status `JAR linked`.
- This confirms the visible profile list and JAR-linked state on the tested device. It does not independently establish restart persistence or game execution.

## Not run / unverified

- APK installation and app launch on a physical Android device: awaiting user testing.
- Profile creation, persistence after force-stop/relaunch, profile removal, and JAR picker behavior on a physical device: awaiting user testing.
- Emulator integration, MIDlet launch, simultaneous sessions, runtime isolation, and automation: not implemented in Trial 1.0.
- No simultaneous-session capacity has been measured or claimed.


## Trial 1.1 engine integration checks

- J2ME Loader upstream candidate baseline: GitHub Actions engine workflow run #12 passed `:app:testOpenDebugUnitTest` and `:app:assembleOpenDebug`; artifact `J2ME-Loader-engine-baseline-open-debug` was uploaded.
- Hub integrated build: pending the latest `Android CI` run for the updated overlay, Hub installer adapter, launch UI, and two session processes.
- Concurrent launch, per-profile RMS and filesystem isolation, same-name resource separation, background continuity, and device RAM/CPU/thermal limits: not yet tested on a physical device.
- The Hub Trial 1.1 package uses the side-by-side debug ID `com.trg.j2mehub.trial11` to avoid replacing the Trial 1.0 installation signed with a different ephemeral CI key.


## Trial 1.1 — Integrated engine validation

- GitHub Actions Android CI run #80: https://github.com/NidzGamingTV/J2ME-Hub/actions/runs/51543104878
- Commit: `7bf09d44bfb08ee7840bc978a9cd11fbcb08b508`.
- The integrated Android build, Hub unit tests, lint task, and Hub-owned lint gate passed.
- User-provided screen recording of Trial 1.1 shows the game preparation toast: `J2ME engine did not return the installed game path.`
- Root cause confirmed against the pinned upstream `AppInstaller`: for a new JAR, `getExistsApp()` remains null until `install()` creates the app record. Hub queried it too early.
- Trial 1.1 device launch: failed. This is a real user-observed failure, not a passed test.

## Trial 1.1.1 — Launch path ordering fix

- Source fix commits move app-record lookup until after installer success, wait for Room persistence, and verify the installed game directory before starting the MIDlet.
- App version is bumped to `0.2.1-trial1.1.1`.
- Package ID is changed to `com.trg.j2mehub.trial111` to install alongside the earlier CI-signed Trial 1.1 APK without overwriting its local profile data.
- GitHub Actions build, unit tests, lint, APK artifact, and physical-device game launch: pending.


## Trial 1.1.1 — CI build validation passed

- Android CI run #82: https://github.com/NidzGamingTV/J2ME-Hub/actions/runs/51544991276
- Commit: `84bcf23e1ef72de4655f4551b35e2cb7ce8397ec`.
- JDK/Android SDK setup: passed.
- Engine integration overlay preparation: passed.
- `:app:testOpenDebugUnitTest`, `:app:lintOpenDebug`, and `:app:assembleOpenDebug`: passed.
- Hub-owned lint gate: passed.
- Artifact: `J2ME-Hub-Trial-1.1.1-integrated-debug`, artifact ID `17750294657`.
- APK: `J2ME_Hub-0.2.1-trial1.1.1-open-debug.apk`, 22,713,357 bytes.
- ZIP/APK integrity check: passed (`unzip -t` reported no errors).
- SHA-256: `c7e691e707b04e327c87a2fa6602fe16a2ab2eedad9e40a5297f766b28d1cf72`.
- Package suffix: `.trial111` (side-by-side install; existing Trial 1.1 data is not overwritten).
- Physical device installation and actual MIDlet launch after the fix: not yet verified.
