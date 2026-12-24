# Trial 1.3.0 — Dynamic Six-Session Acceptance

## Scope

Trial 1.3.0 extends the confirmed two-session Trial 1.2.1 baseline to six declared isolated worker slots. The Hub still has exactly one launcher Activity and one Recent Apps task. Saved profile count remains independent from active sessions.

The six slots are a configured software maximum, not a promise that every device can run six demanding games at once. Practical capacity is determined by memory, game resource use, thermal limits, and Android process management.

Trial 1.3.0 uses a separate debug package suffix (`.trial130`). Keep Trial 1.2.1 installed as the known-good baseline.

## Architecture under test

| Slot | Worker Activity | Isolated process |
|---|---|---|
| 1 | SessionOneActivity | :hub_session_one |
| 2 | SessionTwoActivity | :hub_session_two |
| 3 | SessionThreeActivity | :hub_session_three |
| 4 | SessionFourActivity | :hub_session_four |
| 5 | SessionFiveActivity | :hub_session_five |
| 6 | SessionSixActivity | :hub_session_six |

- The Hub allocator selects the next free lane and returns the same lane when a profile requests its existing assignment.
- Each worker process hosts one MIDlet only, so J2ME Loader static state does not cross worker boundaries.
- Worker Activities stay in the Hub task and export their MIDlet view through the embedded surface protocol.
- Per-profile storage, recovery, and generation-guarded close/resize/exit IPC are retained from Trial 1.2.1.
- The seventh simultaneous live profile must be rejected safely, without closing or corrupting any of the first six.

## Automated CI acceptance

- Six-lane allocator test: all six profiles receive unique lanes.
- Capacity test: a seventh live profile is rejected until a lane is released.
- Worker mapping test: all six process suffixes and Activity class names are unique and correctly paired.
- Existing session recovery, storage layout, lease generation, account/profile, and tab controller tests remain enabled.
- Android lint, Hub-owned lint gate, and integrated Open-debug APK assembly must pass.
- Build overlay verifies all six worker source files exist, all six worker Activities are declared with unique process names, no worker has a separate task affinity, and exactly one launcher Activity remains.

## Physical-device test matrix

These tests must be run on the actual target device. Mark as PASS only with observed results.

| Test | Expected result | Status |
|---|---|---|
| Open 3 different JAR-backed profiles | Three games launch in isolated workers | NOT RUN |
| Open 4th, 5th, and 6th profiles | Each gets a distinct worker lane | NOT RUN |
| Inspect Recent Apps with six workers | Exactly one J2ME Hub task/card | NOT RUN |
| Switch among all six tabs repeatedly | Each game resumes its own view and input | NOT RUN |
| Compare resolution, key mappings, resources | No cross-profile leakage | NOT RUN |
| Create RMS/save data in different profiles | Stores remain independent after app restart | NOT RUN |
| Close one middle tab while others run | Only its worker exits; other games continue | NOT RUN |
| Reopen the closed profile | Prior game installation and save data are reused | NOT RUN |
| Launch a 7th live profile | Clear capacity message; existing six remain intact | NOT RUN |
| Kill one worker while Hub stays alive | Only that profile is recovered | NOT RUN |
| Force-stop and relaunch Hub | Intended live profiles are recovered without duplicate workers | NOT RUN |
| Run six workers for 15 minutes | No crash, resource mixing, or runaway thermal/memory pressure | NOT RUN |

## Capacity and release rules

- Maximum configured capacity: six simultaneous worker processes.
- Device-safe practical capacity: UNVERIFIED until physical tests are complete.
- CI pass proves only automated checks, lint, and APK assembly.
- Do not call Trial 1.3.0 six-session device-tested until the matrix above has evidence.
- Preserve Trial 1.2.1 and Trial 1.3.0 artifacts as separate trial history. Do not replace the working baseline.
