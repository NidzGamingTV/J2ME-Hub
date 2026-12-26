# Trial History

| Trial | Date | Scope | Status |
|---|---|---|---|
| 1.0 | 2026-12-24 | Standalone Android foundation, local account profiles, JAR URI attachment, engine boundary, unit tests, and GitHub Actions | Merged to main; GitHub Actions runs #16, #17 and #18 passed; user screenshot confirms three profiles with JAR linked; restart persistence and emulator execution remain unverified |
| 1.1 | 2026-12-24 | Pin and wire J2ME Loader engine module, private JAR Game Vault, game install/launch adapter, two isolated process activities, persisted lane manager, and CI | Integrated CI run #80 passed; user device recording exposed a new-JAR launch failure; corrected in Trial 1.1.1 |
| 1.2.1 | 2026-12-25 | Isolated per-profile session storage and recovery registry | Implemented in feature branch; physical multi-session isolation still requires device testing |
| 1.3.0 | 2026-12-25 | Six isolated worker processes inside one Hub task | CI-validated; user confirmed two games and one J2ME Hub Recent Apps entry; 3–6 session stability remains unverified |
| 1.8.0 | 2026-12-25 | Cumulative low-end feature suite: Game Vault backup/restore, session controls, macros, reminders, diagnostics and per-profile customization | Automated feature suite added; physical-device acceptance matrix remains NOT RUN |
| 1.8.1 | 2026-12-25 | API compatibility and Hub lint repair | GitHub Actions run #138 passed unit tests, lint and integrated debug APK assembly; physical-device tests not run |
| 1.8.2 | 2026-12-25 | Remove adaptive and manual concurrency caps; retain all six fixed worker lanes and per-profile customization | CI run #141 passed unit tests, Android lint, Hub lint and APK assembly; physical-device tests NOT RUN |
| 1.8.3 | 2026-12-25 | Add local profile search across account/game/IGN/group and sort modes while preserving group filtering and pagination | CI run #142 passed unit tests, Android lint, Hub lint and APK assembly; physical-device tests NOT RUN |
| 1.8.4 | 2026-12-25 | Central pre-converted Game Vault; profiles load shared immutable converted assets directly; config, RMS/data and optimized DEX caches remain profile-specific | CI run #159 passed unit tests, Android lint, Hub-owned lint and integrated APK assembly; physical launch-time performance and device isolation tests NOT RUN |
| 1.8.5 | 2026-12-25 | Reorganize the app into Home, Profiles, Game Vault and Tools pages; simplify profile cards and group advanced actions in Manage profile | CI run #169 attempt 2 passed unit tests, Android lint, Hub-owned lint and integrated APK assembly; physical-device navigation and session-surface tests NOT RUN |
| 1.8.6 | 2026-12-25 | Expand isolated worker processes from 6 to 32; remove six-slot UI/capacity messaging; retain unlimited saved profiles and per-profile process/RMS/config isolation | Source changes committed; CI validation pending; physical 7+ session concurrency and long-run stability NOT RUN |

## Trial 1.0 record

- Target: `NidzGamingTV/J2ME-Hub`.
- Project identity: standalone application; no J2ME ARMAGEDDON or RoleDeck code is included.
- Engine: no emulator runtime is integrated in this trial.
- Live sessions and automation: not implemented.
- CI validation: JUnit, Android lint, and debug APK assembly passed in run #16.
- Device test: app opened; three saved profiles and three JAR-linked statuses visible in the user's screenshot.
- Restart persistence and emulator execution remain unverified.
- Engine feasibility review: a single-process multi-MIDlet architecture is rejected; see `ENGINE_INTEGRATION_SPIKE.md`.

## Trial 1.1 record

- Target branch: `feature/trial-1.1-two-lane-runtime`.
- J2ME Loader upstream is linked at `engine/J2ME-Loader`, pinned to `4c6da8438d9226973820b3de902f35efc225d952`.
- Engine source is not yet integrated into the Hub app; baseline build validation is pending.
- Prototype target: two isolated Android process lanes, each hosting no more than one live MIDlet.
- Added HubEngineInstaller to convert a private Game Vault JAR under the account's session root.
- Added Launch/Resume UI action for profiles with a private JAR copy.
- Added two distinct Android process activities and a persisted session lane manager.
- Integrated Hub APK CI is pending; no simultaneous-game device test is claimed.
- Added private Game Vault with SHA-256 deduplication and schema v2 metadata.
- Added pure-Java two-lane reservation allocator and unit tests; this does not represent live game sessions.
- Device test of private Game Vault import is pending.
- Trial 1.1 debug uses a side-by-side package ID to avoid replacing Trial 1.0 signed with a different ephemeral CI debug key.


## Trial 1.1.1 record

- Target branch: `feature/trial-1.1-two-lane-runtime`.
- Fix: do not query `AppInstaller.getExistsApp()` until after a new JAR has been installed; new apps have no catalogue item before `AppInstaller.install()` creates one.
- Verify the installer returns `STATUS_SUCCESS`, wait for the Room catalogue entry, then validate the installed game directory before launching.
- App version: `0.2.1-trial1.1.1`; side-by-side package ID: `com.trg.j2mehub.trial111` so the earlier ephemeral-debug-signed Trial 1.1 install and its local data remain untouched.
- Build and unit-test validation: passed in Android CI run #82; artifact `J2ME-Hub-Trial-1.1.1-integrated-debug` (ID `17750294657`).
- APK archive integrity: passed; 22,713,357 bytes; SHA-256 `c7e691e707b04e327c87a2fa6602fe16a2ab2eedad9e40a5297f766b28d1cf72`.
- Physical device launch verification: pending user retest; no working MIDlet launch is claimed yet.
| 1.8.7 | 2026-12-26 | Restore saved tabs as lightweight metadata; lazily create a single selected tab surface and reattach only on user selection; add per-tab maximize/minimize while preserving background workers | CI pending; cold-restart ANR and maximize/minimize device tests NOT RUN |
| 1.8.8 | 2026-12-26 | Portrait-only Hub launcher with CI-checked manifest orientation; compact account manager; bulk profile deletion; Setup/Memory routes; lazy secondary pages; full-screen tab maximize/minimize | CI pending; portrait layout, narrow-device fit and 12+ session regression NOT RUN |
| 1.8.9 | 2026-12-26 | Target only foreground/background transition workers for settings updates; eliminate repeat pause broadcasts; dedupe profile render state; 15 FPS background cap; incremental tab strip views; show one full-size game SurfaceView; release inactive worker SurfaceControlViewHosts while KEEP_ALIVE MIDlet processes continue; guard stale settings broadcasts with monotonic revisions; restore foreground render settings after SURFACE_READY; compact dedicated game tab view; prevent embedded worker Activities rotating the shared Hub task | CI #228 PASS: JVM unit-test task, Gradle lint task, APK assembly, Hub-owned lint gate (0 errors/0 warnings); APK artifact uploaded. Physical 12+ session continuity, non-interruption and portrait viewport tests remain NOT RUN |
| 1.8.10 | 2026-12-26 | Add one user-visible special-use foreground keep-alive service to each isolated worker process; patch the actual engine-overlay worker Activity templates with monotonic settings revision handling and background host release; verify attached tabs against process liveness and recreate stale surfaces; take one ActivityManager process snapshot for account status; simplify account actions and replace unclear card controls with Open/Pause/Stop | Source changes in PR #26; automated CI and physical-device validation pending |

