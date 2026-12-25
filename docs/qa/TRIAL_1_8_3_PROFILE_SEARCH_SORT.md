# Trial 1.8.3 — Searchable Profile Library Acceptance

## Release identity and baseline safety

- Release identity: Trial 1.8.3, package suffix .trial183.
- Baseline: Trial 1.3.0 (confirmed single Hub Recent Apps task and two games by the user).
- Install side-by-side. Do not uninstall the baseline app.
- Embedded multi-session hosting requires Android 11 / API 30 or newer.
- Configured maximum is six isolated workers. Actual safe concurrency is device-dependent and remains unverified until tested.

## Implemented modules

### Fixed session capacity and low-end behavior
- Six isolated worker slots are offered without automatic RAM, battery-saver, or thermal session caps.
- No Lite/Balanced/Performance preset or manual session-cap setting is present.
- Profile library search covers account name, game title, IGN and group; search works together with group filtering.
- Profiles can be sorted by recently added, account name, game title or group; pagination resets when search, group or sorting changes.
- Per-profile FPS and render scale remain configurable.
- Background tabs use a fixed lower FPS target; this does not reduce the number of available tabs.
- Android may still stop worker processes or the Hub under severe memory or thermal pressure.
- Profile list paginates in groups of 20 to reduce initial view inflation.
- Vault and session storage sizes are reported.

### Session manager
- Six worker process slots, one isolated process per live MIDlet.
- Single Hub launcher Activity/task.
- Individual pause/resume, resume all, emergency stop all, and close tab.
- Generation-guarded worker commands and recovery state.
- Closing tabs clears recovery intent but does not delete saved profiles or session storage.

### Vault and storage
- Import JAR into immutable SHA-256-deduplicated app-private storage.
- Full profile ZIP export includes profile metadata, settings, private JAR, and profile session directory (including engine data/RMS files present under that root).
- Restore validates allowed ZIP paths, expanded size and entry count, validates the JAR, and checks the stored JAR SHA-256.
- Safe cleanup removes only vault JARs not referenced by any saved profile and stale .part imports older than 24 hours. It does not clean session roots.

### Game customization
- Per-profile target FPS, view scale, virtual keypad overlay opacity, orientation, keep-awake preference and Android key remapping.
- Per-profile settings are passed to the worker at launch and can be updated while the worker is live.
- Sound preference is persisted, but direct audio-mixer mute is NOT implemented in this trial.

### Automation
- Macro recorder captures Android key events delivered to the worker Activity, with timing and generation checks.
- Macro playback replays a bounded sequence (maximum 500 events per macro).
- Touches generated internally by some virtual keyboards may not appear as Android Activity key events and may therefore be absent from recordings.
- Scheduled launch is a notification reminder using an inexact idle-safe alarm. It requires notification permission/settings and a user tap to foreground the Hub. It does not force-launch a game from the background.
- No game-specific automatic network reconnect or auto-login is claimed. A macro may replay a recorded reconnect sequence if the game accepts it.

### Diagnostics
- One-tap report: Android version/device model, RAM/heap/CPU and battery-saver/thermal status for information only, worker occupancy, saved profile names/game titles/JAR presence, and storage usage.
- Diagnostics export does not include logcat, private JAR contents or game saves.

### Profile library search and sort
- Search matching is case-insensitive for account name, game title, IGN and group.
- Search and group filtering combine without exposing unrelated profiles.
- Sort modes cover recent-first, account A–Z, game A–Z and group A–Z.
- Search/sort results continue to paginate in groups of 20.

## Automated test matrix

| Check | Expected | Status |
|---|---|---|
| ProfileLibraryQueryTest | Search across profile fields, group-filter combination and sort order | CI |
| ProfileSettingsTest | Versioned settings encoding, clamp and keymap validation | CI |
| ProfileBackupManagerTest | Reject archive traversal and unknown entries | CI |
| MacroSequenceTest | Event order, encoding and 500-event limit | CI |
| SessionLanePoolTest | Six unique slots, reuse and seventh-slot rejection | CI |
| SessionRecoveryRegistryTest | Intended-session persistence and cleanup | CI |
| SessionStorageLayoutTest | Canonical profile-specific storage roots | CI |
| CompatibilityAdvisorTest | Android 11 embedded-host requirement | CI |
| Android lint | No Hub-owned lint errors | CI |
| Integrated APK assembly | Trial 1.8.3 debug APK | CI |

## Physical-device acceptance matrix

Do not mark any item passed without testing the Trial 1.8.3 APK on the target device.

| Test | Expected | Status |
|---|---|---|
| Install Trial 1.8.3 beside Trial 1.3.0 | Both install; old baseline data unchanged | NOT RUN |
| Create/import profiles and JARs | Library and private Vault work | NOT RUN |
| Search by account name, game title, IGN and group | Matching accounts shown; non-matches hidden | NOT RUN |
| Combine search and group filter | Only profiles matching both remain | NOT RUN |
| Change sort modes and page through results | Ordering stable and pagination correct | NOT RUN |
| Low-memory / thermal / battery-saver pressure | Hub still offers all six worker slots; record any Android process kills or crashes | NOT RUN |
| Launch 2, 3, 4, 5 and 6 games | Each gets isolated process and own surface | NOT RUN |
| Inspect Recent Apps with multiple games | Exactly one J2ME Hub task/card | NOT RUN |
| Launch a seventh game | Safe capacity message; first six continue | NOT RUN |
| Switch tabs repeatedly | Each game's own view/input remains | NOT RUN |
| Pause/resume one profile | Only that worker pauses/resumes | NOT RUN |
| Resume all | Every intended session is restored | NOT RUN |
| Emergency stop all | Workers close; saved profiles/JAR/RMS remain | NOT RUN |
| Restart a single profile | Only its worker is replaced; data remains | NOT RUN |
| Close one tab, then receive a delayed old exit event | A newer session for that profile remains alive | NOT RUN |
| Edit FPS/scale/opacity/orientation/keymap | Changes apply to selected profile only | NOT RUN |
| Record and replay hardware-key macro | Captured sequence replays in same profile | NOT RUN |
| Record with virtual keypad touch controls | Determine which touch events are captured | NOT RUN |
| Create and restore full profile backup | JAR, settings, and session/RMS data restore | NOT RUN |
| Restore malicious traversal ZIP | Restore rejects without writing outside staging | NOT RUN |
| Clean unused vault JARs | Only unreferenced JAR copies removed | NOT RUN |
| Schedule reminder and tap notification | Hub opens target profile | NOT RUN |
| Export diagnostics | Report opens and contains only described fields | NOT RUN |
| Crash one worker while others run | Crash count increments and only that profile recovers | NOT RUN |
| Cancel a scheduled reminder | Reminder is removed and does not notify later | NOT RUN |
| Six sessions for 15 minutes | No crash, resource mixing or unsafe thermal pressure | NOT RUN |

## Release gates

- CI must pass unit tests, lint, Hub-owned lint gate and integrated APK assembly.
- Physical-device rows remain NOT RUN until the user tests them.
- Do not increase beyond six configured workers in this trial; capacity expansion is a separate architecture change.
- Preserve Trial 1.3.0 as the known-good baseline and keep the Trial 1.8.3 build separate.
