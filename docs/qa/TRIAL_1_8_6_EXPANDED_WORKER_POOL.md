# Trial 1.8.6 — Expanded Isolated Worker Pool

## Scope

Expand the app's predeclared isolated Android worker processes from six to 32.

- Each live profile still receives its own worker process and its own Hub session root.
- Saved profile creation remains unlimited and is not tied to active worker count.
- The Home header no longer displays a six-slot limit.
- Tools reports the number of active game sessions only; it does not show a fixed slot denominator.
- No adaptive RAM, battery-saver, thermal or manual concurrency cap is introduced.
- The 32 worker components are declared in the engine manifest overlay and allocated on demand. Unused workers do not start processes.

**Important limitation:** 32 is the configured Android component/process pool ceiling for this build, not a guarantee that a phone can keep 32 games alive. Android may kill background processes under memory pressure and actual concurrency requires device testing.

## Automated validation

| Check | Expected | Status |
|---|---|---|
| SessionLanePoolTest | 32 distinct lanes and process/activity identities; allocate beyond six; reject only after all 32 are assigned | PASSED — CI run #173 |
| Worker source inventory | Session07Activity through Session32Activity exist | PASSED — 26 added worker sources found |
| Manifest overlay | 32 unique worker process declarations, one Hub launcher, one activity per process | PASSED — overlay preparation and APK assembly |
| SessionProcessManager | Allocation, release, generation, reconciliation and exit broadcasts support all enum lanes | PASSED — compiled and unit-tested in CI |
| Android compile | All 26 new workers compile against the pinned engine | PASSED — APK contains all 32 worker class names across 21 DEX files |
| Existing feature suite | Vault, profiles, recovery, settings, macros and session controls remain green | PASSED — `testOpenDebugUnitTest` task succeeded |
| Hub-owned lint | Zero Hub-owned findings | PASSED — 0 errors, 0 warnings; 243 upstream findings separately tracked |
| Integrated debug APK | Trial 1.8.6 side-by-side APK assembles | PASSED — CI run #173; archive and APK integrity verified |

CI build: [Run #173 — successful](https://github.com/NidzGamingTV/J2ME-Hub/actions/runs/51795183690). APK artifact SHA-256: `cf533580ea4b127c1a76c2b294259e3d6ff854961fb01df21dfa3fe0a23a980d`.

## Physical-device acceptance matrix

Do not mark a test passed without installing Trial 1.8.6 and performing the action on an Android device.

| Test | Expected | Status |
|---|---|---|
| Install Trial 1.8.6 | Side-by-side install; Trial 1.3.0, 1.8.4 and 1.8.5 data remain untouched | NOT RUN |
| Create more than six profiles | At least 10 saved profiles can be created without an account-count cap | NOT RUN |
| Launch seven different profiles | All seven start in distinct worker processes and stay inside one J2ME Hub task | NOT RUN |
| Launch eight to twelve profiles | Each running profile gets a unique process and its own session surface | NOT RUN |
| Confirm profile A/B isolation | RMS, settings, emulator config, macros and session recovery remain profile-specific | NOT RUN |
| Switch between active tabs | Game surface and controls follow the selected profile; no process reassignment occurs | NOT RUN |
| Close one profile among many | Only that profile worker stops; other game workers continue | NOT RUN |
| Restart one profile among many | Only the selected profile worker restarts and its RMS is retained | NOT RUN |
| Force-stop/reopen Hub | Surviving workers reconcile correctly; dead workers recover without clearing other profile leases | NOT RUN |
| Open Tools | Active session count is shown without a six-slot denominator or six-slot warning | NOT RUN |
| Run with memory pressure | Record which processes Android terminates; verify surviving profiles recover cleanly without corrupting other RMS data | NOT RUN |
| Launch near the configured pool ceiling | No duplicate worker identity; allocator does not assign one process to two active profiles | NOT RUN |

## Release gates

- CI must pass unit tests, Android lint, Hub-owned lint and integrated APK assembly.
- Verify the 32 unique manifest process declarations and source classes.
- Do not claim 32 simultaneous games are device-tested until a physical device sustains them.
- Keep the single Hub Recent Apps task and per-profile runtime/storage isolation unchanged.
