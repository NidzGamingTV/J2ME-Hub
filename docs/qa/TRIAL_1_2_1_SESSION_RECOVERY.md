# Trial 1.2.1 — Session Isolation & Recovery Acceptance

## Scope

Trial 1.2.1 keeps the Trial 1.2.0 single-Hub-Activity/task architecture and the two isolated J2ME worker processes. It does not increase the simultaneous-session limit.

Trial 1.2.1 uses a separate debug application ID (`.trial121`) because GitHub-hosted debug builds do not share a guaranteed signing certificate. This protects the installed Trial 1.2.0 baseline from an incompatible update attempt. The old app and its internal profiles/JARs remain untouched; create or import the test profiles/JARs separately in Trial 1.2.1.

## Changes under test

- Each profile receives a canonical `files/sessions/profile_<id>` storage root.
- The engine's Config-derived converted games, emulator config, data, and virtual filesystem roots are scoped to that profile root.
- JAR installation is serialized because the upstream engine's `Config` paths are static within the Hub process.
- A persistent recovery registry records which profiles are intended to have live sessions.
- The Hub reattaches surviving workers or relaunches a worker after process loss.
- Closing a tab removes its recovery intent but does not delete the saved profile, private JAR, or profile storage.
- Worker exit notifications are handled by the Hub-process receiver, which clears the lane lease and recovery marker in the same process that owns the shared registry.
- Each lane assignment carries a generation token; delayed exit, close, or resize messages from an older worker cannot affect a newer assignment for the same profile. A profile cannot relaunch in its occupied lane until the closing worker process has exited.

## Automated CI acceptance

- `SessionStorageLayoutTest`: profile roots are distinct, canonical, and created under the Hub sessions directory.
- `SessionRecoveryRegistryTest`: ordering, duplicate start, stop, and corrupted preference recovery.
- Existing account/profile, tab controller, and lane-pool tests remain enabled.
- Android lint, integrated Open-debug APK assembly, and the Hub-owned lint gate must all pass.

## Physical-device test matrix

These tests require a device running Android 11 or newer. Mark each item only after an actual device run.

| Test | Expected result | Status |
|---|---|---|
| Launch two different profiles simultaneously | Both games display and remain isolated | NOT RUN |
| Switch repeatedly between both tabs | Each game returns to its own view and state | NOT RUN |
| Compare game resources, resolution, and input settings | No cross-profile leakage | NOT RUN |
| Create RMS/save data in profile A | Profile B cannot see or overwrite it | NOT RUN |
| Close profile A's tab | A's saved profile/JAR/data remain; A is no longer auto-restored | NOT RUN |
| Reopen profile A | Its existing game install and persistent data are reused | NOT RUN |
| Force-stop Trial 1.2.1, then reopen it | Intended live tabs are recovered where their profile/JAR still exists | NOT RUN |
| Kill one worker while Hub remains available, then resume | The lost worker is relaunched into its own isolated lane | NOT RUN |
| Remove a profile that was previously live | Its recovery marker is removed; remaining profile still works | NOT RUN |
| Inspect Android Recent Apps after recovery | Exactly one J2ME Hub task is shown | NOT RUN |

## Known limit

There are two live worker lanes in Trial 1.2.1. Saved profile count is independent from live-session capacity. Dynamic third-and-later concurrent sessions are a later trial.

## Release rule

A passing CI run proves compilation, automated tests, and lint only. It does not mark any physical-device row as passed. Trial 1.2.1 must not be described as device-validated until the device matrix has evidence.
