# Trial 1.8.10 — Worker Liveness and Simple Account UI

## Reported problems
- Background tabs stop or disappear while switching among accounts.
- The portrait account manager has unclear labels and too many small actions.

## Changes
- Add a user-visible foreground keep-alive service in each isolated worker process. It is started when that worker Activity is created and stopped only when that profile session closes.
- Declare each nested worker service in the same isolated Android process as its matching worker Activity, with the Android 14+ `specialUse` foreground-service type and the required permissions/subtype declaration.
- Patch the actual `engine-overlay` worker Activity sources during the build. Background settings commands are rejected when stale, then release the worker's remote display host only after the Hub has mounted the returned surface.
- Check the worker process before reusing cached attached/ready tab state. If Android killed it, remove the stale surface and relaunch that profile on selection while keeping its profile, JAR, RMS and recovery state.
- Preserve each profile's configured FPS in background tabs. The pinned engine's Canvas FPS limiter sleeps in its buffer-flush path, which may share the game's update thread; releasing the inactive display host saves graphics-buffer memory without throttling the game loop.
- Collect the running worker process names once per account-list refresh instead of scanning ActivityManager once per card.
- Replace the unclear toolbar with Games, Tools and + Account. Show Delete selected only while one or more checkboxes are selected.
- Replace tiny Proxy/Open/Close actions with Launch/Open, Pause/Resume and Stop. Remove Proxy from account cards because proxy routing is not implemented.
- Show the actual running process count instead of a static 32-worker label.

## Validation matrix
| Check | Expected | Status |
|---|---|---|
| Unit tests and source lint | Pass with no Hub-owned errors/warnings | PASS — CI #232; Hub-owned lint gate 0 errors/0 warnings |
| Integrated debug APK | Trial 1.8.10 APK builds and manifest contains 32 worker services in matching processes | PASS — CI #232; artifact 17891610976 |
| 32 worker overlay templates | Monotonic revision guard, background host release, service start/stop are injected | PASS — CI #232; all 32 templates validated |
| Account list | One process snapshot is used for all profile cards | SOURCE REVIEW |
| Account card actions | Clear Open/Pause/Stop controls; Pause disabled if not live | SOURCE REVIEW |
| Worker process kill recovery | Selecting a dead worker creates a new surface and relaunches the same profile | NOT RUN ON DEVICE |
| 12+ live game sessions | Background sessions continue at their configured game-loop speed while switching rapidly across tabs | NOT RUN ON DEVICE |
| Cold restart and reattach | Saved accounts/data remain intact; workers restart only when selected | NOT RUN ON DEVICE |
| 15-minute soak | No unexplained session interruption, ANR, or thermal instability | NOT RUN ON DEVICE |

## Limits
- A foreground service raises process importance but Android and device vendors can still terminate a process under severe memory, thermal or policy constraints.
- The service uses Android's `specialUse` type for a user-started embedded J2ME game session. Distribution through Google Play may require review and approval of the declared use case.
- This build has not been physically tested on the target handset or VMOS device. CI success must not be treated as proof of 12+ tab continuity.
- See [Trial 1.8.10 build verification](TRIAL_1_8_10_BUILD_REPORT.md) for package identity, APK hash and artifact details.


## Build artifact
- CI run: [#232 — success](https://github.com/NidzGamingTV/J2ME-Hub/actions/runs/51895165115)
- Artifact: `J2ME-Hub-Trial-1.8.10-worker-liveness-simple-ui-debug` (ID `17891610976`)
- APK: `J2ME_Hub-0.8.0-trial1.8.10-open-debug.apk`
- Package/version: `com.trg.j2mehub.trial1810`, versionCode `21`, versionName `0.8.0-trial1.8.10-open`
- APK SHA-256: `d47bb186d950cd0692b3297a1cacfef2411bacda44a69b0eac7da8c6b70501b9`
- ZIP integrity and compiled manifest checks: PASS. The APK is a debug test build, not a release-signed build.
- Device acceptance remains NOT RUN.
