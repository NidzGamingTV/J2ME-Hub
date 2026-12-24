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
