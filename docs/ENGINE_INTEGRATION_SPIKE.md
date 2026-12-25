# Engine Integration Spike — J2ME Hub

Date: 2026-12-24  
Status: Source inspection complete; upstream engine pinned as a Git submodule for isolated baseline validation. Engine is not yet integrated into the J2ME Hub app.

## Project boundary

J2ME Hub remains an independent application and repository. It is not derived from J2ME ARMAGEDDON or RoleDeck. The candidate below is a separate third-party open-source emulator project being evaluated for runtime compatibility only.

## Candidate

- Project: [J2ME Loader](https://github.com/nikita36078/J2ME-Loader)
- Reviewed upstream commit: `4c6da8438d9226973820b3de902f35efc225d952` (2026-12-13)
- Upstream README describes an Android J2ME emulator supporting 2D/3D games and per-application settings.
- Root license: Apache License 2.0.
- License review is still required for every imported source file and dependency. For example, the upstream `javax/microedition/rms/RecordStore.java` header explicitly offers Apache 2.0 or LGPL 2.1-or-later as alternative terms. Preserve copyright and license notices and record all third-party dependencies.

## Findings from source inspection

### Process-level singleton runtime

The upstream manifest declares `javax.microedition.shell.MicroActivity` with `android:process=":midlet"`. All instances of that component therefore use the same named Android process unless the component/process layout is deliberately changed.

The engine has mutable static state that is scoped to that Android process:

- `MidletThread`: one static `instance` and one static `startAfterDestroy` hand-off.
- `Display`: one static `instance` and one static event queue.
- `ContextHolder`: one current Activity reference, display, virtual keyboard, vibration controller and activity-result listener collection.
- `AppClassLoader`: one static loader reference, resource ZIP, data directory and old resource directory.
- `MidletSystem`: one static system-property map.
- `RecordStore`: one static `AndroidRecordStoreManager` instance.

This makes multiple concurrently running MIDlets in the same process unsafe without a substantial session-context refactor. A new classloader for each JAR alone is not sufficient because the emulator APIs and their static state are still loaded by the shared parent application classloader.

### Account data and resources

`AppClassLoader.setDataDir(appDir)` derives the MIDlet data folder from the converted application directory. The RMS manager also reads/writes under `AppClassLoader.getDataDir()`. The resource ZIP and legacy resource directory are held in static fields.

Therefore each live account session needs its own converted-app directory / stable per-account data directory, with its own resources, configuration, RMS namespace and save files. Do not let two accounts point to the same mutable per-game directory.

### Shared virtual filesystem needs additional work

Upstream `Config.getFsInternalDir()` returns the emulator-wide `fs/c/` directory, and the non-legacy external filesystem path is also rooted at the emulator-wide directory. These paths are not automatically account-isolated by changing only the converted game folder. Before multi-account use, the J2ME Hub adapter must route each session's virtual filesystem to a profile-specific root or an explicitly designed shared area. The default must be profile-private.

### Lifecycle and tab switching

`MicroActivity.onPause()` calls `MidletThread.pauseApp()` unless pause suppression is active or that game's configuration disables pause. This is ordinary emulator lifecycle behavior; it does not automatically satisfy J2ME Hub's Instant Tab Switching requirement.

`MicroActivity.onDestroy()` calls `MidletThread.destroyApp()`. The MIDlet thread implementation schedules process termination when destroyed. Session close/recovery behavior must therefore be coordinated with the process slot and saved game state.

J2ME Hub will need an explicit app-initiated tab-switch lifecycle path that can preserve a background MIDlet when safe, while still allowing normal Android backgrounding, phone calls and memory-pressure handling to pause or recover it. This must be tested with actual games, not assumed from Activity navigation.

## Proposed runtime architecture

1. Keep the J2ME Hub launcher/profile library in the main application process.
2. Use a small, fixed pool of isolated session process lanes. Each lane hosts at most one live MIDlet and is assigned to one account profile at a time.
3. Declare a distinct Android component/process for every lane; do not send multiple MIDlets into the upstream shared `:midlet` process.
4. Give each lane an explicit profile ID and per-profile converted-game, resource, configuration, RMS and virtual-filesystem paths.
5. Keep 50+ profiles stored without requiring 50+ running processes. The number of live lanes is a measured device/thermal/RAM decision; no simultaneous-session count is promised yet.
6. Preserve the user's Instant Tab Switching choice by suppressing the MIDlet pause only for a deliberate in-app lane switch where tests show it is safe. Normal system lifecycle and process reclamation remain possible.

## Required proof before enabling multiple sessions

- One test JAR can launch and operate in one isolated lane.
- Two different profiles can run different JARs simultaneously in two different processes.
- Each profile's RMS/RecordStore data remains private after closing and reopening the other profile.
- Same-named resource files from different JARs never cross-load.
- Virtual filesystem writes remain in the correct account's private root.
- Switching between two live lanes does not accidentally call pause/start in a way that logs the game out or restarts it.
- Closing one lane cannot kill or corrupt the other lane.
- Force-stop/restart and Android low-memory behavior are recorded, including loss of unsaved in-memory progress.
- RAM, CPU, heat, frame pacing and network continuity are measured on the actual target phone.

## Decision

J2ME Loader is a plausible engine candidate, but a single-process multi-MIDlet design is rejected based on its current static singleton structure. The first implementation spike should be a two-lane isolated-process prototype, not 50 simultaneous sessions. The upstream source is linked, not copied, at `engine/J2ME-Loader` and pinned to `4c6da8438d9226973820b3de902f35efc225d952`. The separate `J2ME Engine Candidate CI` workflow will build it as an isolated baseline; that APK is not a J2ME Hub release.
