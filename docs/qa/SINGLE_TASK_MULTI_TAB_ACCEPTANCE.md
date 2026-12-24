# QA Acceptance Matrix — Single Hub Task / Multiple In-Hub Tabs

Date: 2026-12-24  
Status: Test plan; no test in this document is marked passed without execution  
Parent: [Issue #3](https://github.com/NidzGamingTV/J2ME-Hub/issues/3)

## Release invariant

The Android system must expose exactly one J2ME Hub task/card in Recent Apps. Each open account/game tab is a child view/session managed by the Hub Activity. A separate session Activity, task, or Recent Apps card fails this acceptance requirement.

Saved profile count and live session count are separate. Supporting 50+ saved profiles does not imply 50+ simultaneously running MIDlets.

## Test environment record

For every device run, record:

| Field | Value |
|---|---|
| Device make/model | NOT RUN |
| Android version / API | NOT RUN |
| Build fingerprint | NOT RUN |
| J2ME Hub version / package ID | NOT RUN |
| Build commit / APK SHA-256 | NOT RUN |
| Test JAR names and SHA-256 | NOT RUN |
| Available RAM before test | NOT RUN |
| Available RAM during two-tab test | NOT RUN |
| Battery / thermal condition | NOT RUN |
| Network type and signal | NOT RUN |
| Tester / date | NOT RUN |

Attach logcat, Hub log export, Recent Apps screenshots/recording, process/task identifiers and test JAR hashes to the run record. Never include game passwords or credentials in logs.

## A. Automated JVM tests

| ID | Scenario | Expected result | Evidence | Status |
|---|---|---|---|---|
| JVM-01 | Open two different profile IDs | Two distinct ordered tab entries; second is active | Unit test report | NOT RUN |
| JVM-02 | Open same profile ID again | Existing tab selected; no duplicate tab | Unit test report | NOT RUN |
| JVM-03 | Select unknown profile | Selection rejected; current tab unchanged | Unit test report | NOT RUN |
| JVM-04 | Close inactive tab | Tab removed; active tab unchanged | Unit test report | NOT RUN |
| JVM-05 | Close active tab | Adjacent tab selected deterministically | Unit test report | NOT RUN |
| JVM-06 | Close final tab | No active tab remains | Unit test report | NOT RUN |
| JVM-07 | Save and restore tab metadata | Order and selected profile restored | Unit test report | NOT RUN |
| JVM-08 | Tab close operation | Does not call profile deletion or Game Vault deletion | Unit test/code review | NOT RUN |
| JVM-09 | Multiple labels with same name | Tabs remain distinct by stable profile ID | Unit test report | NOT RUN |
| JVM-10 | Invalid profile IDs | Rejected before state mutation | Unit test report | NOT RUN |

## B. Static / manifest checks in CI

| ID | Scenario | Expected result | Evidence | Status |
|---|---|---|---|---|
| STATIC-01 | Inspect launcher manifest and task affinities | One launcher/root Hub Activity; no session-specific top-level Activities/tasks as user-visible tabs | Parsed merged manifest | NOT RUN |
| STATIC-02 | Inspect code that opens a tab | It calls the in-Hub tab/session host API; does not call startActivity for a game tab | Static check / code review | NOT RUN |
| STATIC-03 | Inspect Recent Apps / recents flags | No workaround that merely hides separate session cards while leaving independent top-level tasks | Manifest review | NOT RUN |
| STATIC-04 | Inspect worker process declarations | Worker services/processes do not declare their own launcher/top-level Activities | Parsed merged manifest | NOT RUN |
| STATIC-05 | Verify profile and Game Vault migrations | Existing profile/JAR metadata columns and rows remain valid | Migration tests | NOT RUN |

## C. Physical device — single task and tab UX

| ID | Scenario | Steps | Expected result | Status |
|---|---|---|---|---|
| DEVICE-01 | Open first account tab | Install test APK, create/import a valid profile, open it as a tab | Game surface appears within Hub; one Hub card in Recent Apps | NOT RUN |
| DEVICE-02 | Open second account tab | Return to Hub tab UI and open a different profile | Second tab appears inside the same Hub window; Recent Apps still has one Hub card | NOT RUN |
| DEVICE-03 | Switch tabs repeatedly | Switch A → B → A → B while games are active | Visible surface changes; no new top-level Activity/task appears | NOT RUN |
| DEVICE-04 | Close tab | Close B from the tab strip | B tab closes; saved profile and JAR stay in library; A remains active | NOT RUN |
| DEVICE-05 | Reopen closed profile | Re-open B from saved account library | New B tab opens without duplicating profile or deleting old save data | NOT RUN |
| DEVICE-06 | Hub background/foreground | Press Home, wait, return using Recent Apps | One Hub card returns to the same Hub; session state matches documented policy | NOT RUN |
| DEVICE-07 | Back navigation | Press Android Back from a selected game tab | Does not unexpectedly open a new task or close unrelated tabs | NOT RUN |
| DEVICE-08 | Screen rotation / configuration | Rotate device while tabs are open | Tab order, selected tab and host surface recover without duplicate sessions | NOT RUN |

## D. Runtime and per-profile isolation

Use two distinct valid JARs and separate account profiles. Also include test fixtures with colliding resource names and distinct RMS values.

| ID | Scenario | Expected result | Evidence | Status |
|---|---|---|---|---|
| ISO-01 | Two games active at once | Both games remain operational in their own tabs | Video + logs + PID/session IDs | NOT RUN |
| ISO-02 | Same-named resource collision | Each game loads its own resource bytes; no cross-load | Instrumented resource hashes / screenshots | NOT RUN |
| ISO-03 | RMS namespace | Profile A cannot enumerate/read/write Profile B RecordStores | Per-profile RMS dump and test logs | NOT RUN |
| ISO-04 | Config and virtual filesystem | Writes from A are only visible under A's private roots | Filesystem assertions | NOT RUN |
| ISO-05 | Cache and save data | Cache and save files are routed to the owning profile | Filesystem assertions | NOT RUN |
| ISO-06 | Input routing | Touch/key events reach selected visible tab only, except explicit background policy | Input logs / game observation | NOT RUN |
| ISO-07 | Audio and vibration | Audio focus/vibration requests follow explicit active-session policy | Device recording / logs | NOT RUN |
| ISO-08 | Close one tab | Closing A does not stop or corrupt B | Session IDs + game observation | NOT RUN |
| ISO-09 | Worker crash | One session failure shows a recoverable tab error; other session continues | Crash injection logs | NOT RUN |

## E. Lifecycle, recovery and resource limits

| ID | Scenario | Expected result | Evidence | Status |
|---|---|---|---|---|
| LIFE-01 | Hub Activity recreation | Open tab metadata/order and active tab restore | Activity lifecycle logs | NOT RUN |
| LIFE-02 | Hub process killed by Android | App reopens with saved profiles and recovery state; no phantom live tab | Force-stop/relaunch log | NOT RUN |
| LIFE-03 | Single worker process dies | Only affected tab becomes crashed/stopped; another tab remains usable | Worker PID + binder death logs | NOT RUN |
| LIFE-04 | Incoming call / interruption | Audio and MIDlet lifecycle follow defined pause/resume behavior | Device test recording | NOT RUN |
| LIFE-05 | Low memory | Hub follows an explicit pause/stop/recover policy; no false “running” state | Memory pressure test | NOT RUN |
| LIFE-06 | Repeated tab switching | No progressive leaks, frozen UI or runaway thread count | Repeated-run logs | NOT RUN |
| LIFE-07 | Heat/battery/network | Sustained two-tab operation remains within agreed device limits | Temperature/RAM/CPU/network measurements | NOT RUN |
| LIFE-08 | App update | Existing profiles and JAR Vault content remain readable after additive schema migration | Backup + before/after data audit | NOT RUN |

## F. Release gates

A candidate may be called **CI-built** only after the expected tests and APK artifact are successful.

A candidate may be called **device-testable** only after the APK installs and launches the Hub UI.

A candidate may be called **single-task tab prototype** only after DEVICE-01 through DEVICE-05 pass on the target device and Recent Apps evidence shows one card.

A candidate may be called **two-tab runtime verified** only after ISO-01 through ISO-09 and the required lifecycle tests pass on the target device.

A stable release requires all required gates, a rollback/backup plan for profile and save data, and a test report that separates PASS, FAIL and NOT RUN. Do not substitute a successful Gradle build for runtime/device evidence.

## Required test artifacts

- CI run URL and artifact ID.
- APK exact filename, package ID, version, byte size and SHA-256.
- Build commit SHA and pinned engine commit.
- Merged manifest used by the APK.
- JUnit and instrumentation XML reports.
- Logcat filtered by Hub/session IDs, with secrets removed.
- Screen recording showing at least two in-Hub tabs and exactly one Recent Apps card.
- Per-profile resource and RMS isolation evidence.
- Device and memory/thermal test notes.
