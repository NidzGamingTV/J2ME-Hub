# Architecture Decision — One Hub Task, Multiple In-Hub Game Tabs

Date: 2026-12-24  
Status: Proposed; requires a minimal device proof-of-concept before implementation approval  
Parent: [Issue #3](https://github.com/NidzGamingTV/J2ME-Hub/issues/3)

## Decision to enforce

The Android user must see exactly one **J2ME Hub** task/card in Recent Apps. Account/game tabs must be visible and switchable inside the Hub's own screen. A game tab must not launch a top-level Activity or create its own task.

The current Trial 1.1 `SessionOneActivity` and `SessionTwoActivity` approach is rejected as the product tab architecture. The two distinct process names, `singleInstance` launch mode and distinct task affinities intentionally create independent session tasks. That explains the two separate Recent Apps cards in the user's recording. It is not the UI model the user requested.

The profile library and Game Vault remain valuable and should be kept. The runtime host/presentation layer is what must change.

## Repository and engine revision inspected

- Hub branch used for this decision: `feature/trial-1.1-two-lane-runtime`.
- Engine: `engine/J2ME-Loader`, pinned at `4c6da8438d9226973820b3de902f35efc225d952`.
- Hub entry point: `app/src/main/java/com/trg/j2mehub/MainActivity.java`.
- Hub installer: `engine-overlay/java/ru/woesss/j2me/installer/HubEngineInstaller.java`.
- Session activities: `engine-overlay/java/javax/microedition/shell/SessionOneActivity.java` and `SessionTwoActivity.java`.
- Build-time overlay: `tools/prepare_engine_hub_build.py`.
- Current project minimum Android API: 21 (`gradle/libs.versions.toml`).

## Source facts: why the current approach is not an in-Hub tab system

### Android component/task ownership

- `MainActivity.launchProfile()` picks PRIMARY/SECONDARY and starts `SessionOneActivity` or `SessionTwoActivity`.
- `tools/prepare_engine_hub_build.py` declares each session component with a separate process name (`:hub_session_one`, `:hub_session_two`), `launchMode="singleInstance"`, and a distinct task affinity.
- Each session Activity extends upstream `MicroActivity`, which calls `setContentView()` on its own Activity window and owns its own Activity lifecycle.
- Result: each game is a top-level Android Activity/task, not a child view within the Hub's single Activity. The observed separate Recent Apps entries are consistent with this component/task configuration.

### Process-wide J2ME Loader state

The pinned engine is currently structured around process-wide static state. At minimum, the following needs an explicit owner before multiple concurrent MIDlets can safely share one process:

| Source class | Observed global state / behavior | Required session ownership |
|---|---|---|
| `javax.microedition.shell.MidletThread` | Static `instance`, static `startAfterDestroy`, static pause/resume/destroy methods | One lifecycle/thread controller per MIDlet session |
| `javax.microedition.lcdui.Display` | Static singleton `instance`, static `EventQueue`, static pointer/touch state | One Display and event queue per MIDlet; all callbacks routed by session ID |
| `javax.microedition.util.ContextHolder` | Static current Activity, display, virtual keyboard, vibration controller, activity-result listeners and permission routing | Per-session host bridge; Activity permissions/results delegated to the one Hub Activity |
| `javax.microedition.shell.AppClassLoader` | Static loader, resource ZIP, data directory and legacy resource directory | One class loader/resource set/data root per session |
| `javax.microedition.shell.MidletSystem` | Static MIDlet property map | Per-session properties, including command-line and device properties |
| `javax.microedition.rms.RecordStore` | Static `AndroidRecordStoreManager` | Per-session RMS manager and profile-private data root |
| `ru.playsoftware.j2meloader.config.Config` | Static emulator/data/config/app/filesystem directory roots | Explicit profile/session path object; no mutable global root switching between live sessions |
| `javax.microedition.shell.MicroLoader` | Calls static Display initialization; accesses global cache, filesystem, config, sound-bank and app data paths | Session-scoped loader and resource setup |
| `javax.microedition.lcdui.event.EventQueue` | Static immediate flag and per-instance event queue; Display currently owns one static queue | Queue lifetime and event delivery tied to one session |

These are observed in the pinned source files above; this list is a minimum inventory, not a claim that every singleton has been found. The rest of the engine must be searched for timers, audio engines, input handlers, vibration, permission callbacks, GL/rendering state and caches before a same-process refactor is considered complete.

### Account data isolation is more than a separate JAR folder

The existing adapter changes the J2ME Loader `Config` root for each session before conversion. That is useful for sequential preparation, but a mutable static `Config` root cannot represent two simultaneously active sessions in the same process. `AppClassLoader`, RMS and `ContextHolder` must all resolve files through the session that owns the calling MIDlet. The Hub must preserve independent:

- converted DEX/JAR resources and legacy resource directories;
- MIDlet `RecordStore` / RMS data;
- per-game configuration and virtual keyboard settings;
- virtual internal and external filesystem roots;
- cache, save files, screenshots and any game-specific temporary files;
- lifecycle, permission, activity-result, input, audio and callback routing.

Never share writable per-account folders merely because the original JAR bytes are identical. Immutable imported JAR bytes may be deduplicated; writable runtime state must remain profile-private.

## Options evaluated

### Option A — One Activity with multiple in-process SessionContexts

**Shape**

`MainActivity` remains the only Android Activity/task. The Hub view tree owns a tab strip and one display container per open session. Each game runs with a newly introduced `SessionContext` containing its own MIDlet lifecycle, Display/event queue, class loader/resources, system properties, RMS manager, configuration paths, virtual filesystem, timers/audio/input and callbacks.

**Advantages**
- Directly matches the product model: all tabs and surfaces are children of the Hub UI.
- No remote surface transport or per-session process management.
- Can potentially support Android API 21+ once the engine is fully refactored.

**Risks**
- The current engine is not designed for this. Converting its static APIs to session-owned objects is a cross-cutting runtime refactor.
- Parent-loaded J2ME API classes still share static state even when each game JAR is loaded by a different class loader. A new game class loader alone is not isolation.
- A bug in one MIDlet may corrupt or crash the Hub process and every other active tab.
- One Activity's lifecycle and one UI thread need carefully designed ownership for hidden/background tab views, input and renderer callbacks.

**Assessment:** Best eventual pure in-process architecture, but highest engine-refactor and crash-isolation risk. Do not implement it as a superficial class-loader-only change.

### Option B — One Hub Activity with isolated worker processes embedded as child surfaces

**Shape**

The Hub is still the only user-visible Activity/task. Each active game can live in an isolated worker process (one MIDlet per process, retaining the current engine's process isolation) but the worker exposes a **View hierarchy / rendered surface**, not a top-level Activity. The Hub embeds each session's `SurfaceControlViewHost.SurfacePackage` into its own `SurfaceView` and switches which surface is visible as the user changes tabs.

**Public Android API support**
- `SurfaceControlViewHost` and `SurfaceControlViewHost.SurfacePackage` were added in API 30. Android documents this as a way to embed a View hierarchy from one process in another; the host attaches the package through `SurfaceView.setChildSurfacePackage()`.
- This is a supported public SDK surface-embedding API, not a promise that an existing Activity can be embedded unchanged. The upstream `MicroActivity` must be refactored so the engine UI is a hostable View tree with a session lifecycle, rather than its own Activity window.
- The Hub owns permission prompts, Activity results, orientation policy and top-level lifecycle, and delegates requests to the worker using a narrow session bridge.
- Existing project `minSdk=21` means the API 30+ path needs runtime/API guards. Devices below API 30 must either use a validated single-live-session fallback or a separately approved same-process path; do not silently pretend to support multiple live sessions there.

**Advantages**
- Preserves the process isolation that the current engine needs because of static singletons.
- Still produces a single Hub task / Recent Apps entry if worker processes expose only embedded views and never start their own Activity/task.
- A worker process crash can be isolated to one tab, subject to Hub service/binder recovery.

**Risks**
- This is a meaningful engine extraction: Activity window code, permission requests, Activity results, keyboard, orientation, audio focus, immersive mode and input must be split from the MIDlet view/runtime.
- Cross-process SurfacePackage lifetime, touch/input dispatch, accessibility, resize, Binder death, worker restart and resource release need real-device testing.
- Rendering and interaction support must be proved on the target Android versions and OEM devices before relying on this for the main architecture.

**Assessment:** Recommended first proof-of-concept because it retains per-session process isolation while allowing one Hub Activity to own the tab UI. Build a single-worker embedded-view spike first; then prove two tabs and two workers. Keep the same-process SessionContext refactor as the alternative/future path if the surface-host route has unacceptable OEM/API limitations.

### Option C — Activities launched on virtual displays / secondary displays

Android exposes `DisplayManager.createVirtualDisplay()` and `ActivityOptions.setLaunchDisplayId()`, but these APIs do not automatically transform an Activity into a child tab in the Hub's View hierarchy. A virtual display renders to a provided `Surface`; launching an Activity on a secondary display is a different operation with feature/display eligibility and lifecycle constraints. The Activity still needs an explicitly verified embedding/task model to avoid separate task cards.

**Assessment:** Not the primary design. Only revisit if a prototype demonstrates, on the target devices, a single Recent Apps entry and real interactive in-Hub tabs. Do not rely on hidden APIs or system-only permissions.

### Option D — Keep SessionOneActivity/SessionTwoActivity and merely change task affinity, labels or Recent Apps flags

Changing labels, task affinity, `excludeFromRecents`, launch modes or activity stack behavior does not create a tab surface inside the Hub. It may hide a card or alter task grouping while preserving separate Activity windows and lifecycle. It does not satisfy the visible in-Hub tab requirement.

**Assessment:** Rejected.

## Recommended phased implementation

1. **Lock the Hub shell.** Keep exactly one launcher Activity and task. Add the tab model/strip in the Hub view tree; a tab only holds a stable profile ID and UI/session handle. Do not start a session Activity from a tab.
2. **Extract one hostable engine surface.** Split upstream `MicroActivity` into a lifecycle controller plus a view hierarchy that can be placed inside a `SurfaceControlViewHost`. Preserve current single-game behavior while moving window/permission/result callbacks behind a host interface.
3. **Run one embedded worker.** Create one session worker service/process that returns a `SurfacePackage`; host it in a Hub `SurfaceView`. Prove touch, keyboard, resize, display orientation, audio, pause/resume and clean destruction on the actual target phone.
4. **Run two isolated workers as tabs.** Add tab/session IDs and a binder lifecycle contract. Keep one worker per MIDlet process; two child surfaces live in the same Hub Activity. Switching tabs changes the visible surface without launching another Activity or task.
5. **Make profile data private by construction.** Every worker receives an immutable `SessionSpec` of profile ID, converted asset path, RMS root, config root, VFS roots and cache root. No session may mutate a process-global path to select another account.
6. **Recovery and capacity gate.** Reconnect one failed worker without destroying other tabs, restore tab metadata after Hub recreation, pause or stop sessions under memory pressure, and measure RAM/CPU/thermal/network behavior. Add more live workers only after measured stability; saved profile count remains independent.

## Required acceptance tests

### Task and UI
- Android Recent Apps shows one J2ME Hub card after opening at least two game tabs.
- Opening, selecting and closing tabs never starts a top-level session Activity or creates another task.
- Selecting a tab changes only the visible surface; the Hub remains the foreground/root Activity.
- Closing a tab does not delete its profile, Game Vault JAR, RMS, configuration or saves.

### Runtime and data isolation
- Two different game JARs run at the same time in different account sessions.
- Identically named resource files resolve to each game's own JAR.
- RecordStore names/contents cannot be read or overwritten by another profile.
- Configuration, virtual filesystem, cache and save paths are proven profile-private.
- Pausing, resuming, closing or crashing one worker does not pause/destroy/corrupt another worker.
- Hub Activity recreation restores tab order and selected tab; explicit worker death is detected and shown as recoverable, not silently marked live.

### Platform and stability
- Verify minimum supported OS behavior separately (API 21–29 fallback vs API 30+ embedded surface path).
- Verify on the actual target Android 11 device and another Android 13+ device if available.
- Verify touch, hardware keys, virtual keyboard, orientation/resize, audio focus and permission/activity-result flows.
- Record actual PIDs, task IDs/Recent Apps screenshot, test JAR identities, RAM and thermal observations.
- Force-stop, backgrounding, incoming call/interruptions and low-memory kill must have explicit expected behavior.

A CI build alone does not pass any physical-device acceptance test.

## Source references

### Pinned engine source inspected
- `app/src/main/java/javax/microedition/shell/MicroActivity.java`: Activity window, `setContentView`, MicroLoader initialization, onResume/onPause and onDestroy/MIDlet destruction.
- `app/src/main/java/javax/microedition/shell/MidletThread.java`: static `instance`, static `startAfterDestroy`, global lifecycle methods.
- `app/src/main/java/javax/microedition/lcdui/Display.java`: static Display singleton and static EventQueue.
- `app/src/main/java/javax/microedition/lcdui/event/EventQueue.java`: event queue and processing thread.
- `app/src/main/java/javax/microedition/util/ContextHolder.java`: static Activity/view/permission/callback holders.
- `app/src/main/java/javax/microedition/shell/AppClassLoader.java`: static loader, resource ZIP and data path.
- `app/src/main/java/javax/microedition/shell/MidletSystem.java`: static MIDlet property map.
- `app/src/main/java/javax/microedition/rms/RecordStore.java` and `app/src/main/java/javax/microedition/rms/impl/AndroidRecordStoreManager.java`: static RMS manager and AppClassLoader/ContextHolder-backed storage.
- `app/src/main/java/javax/microedition/shell/MicroLoader.java`: static Display reset and global cache/VFS/config setup.
- `app/src/main/java/ru/playsoftware/j2meloader/config/Config.java`: static emulator/data/config/app/VFS roots.

### Current Hub implementation inspected
- `app/src/main/java/com/trg/j2mehub/MainActivity.java`: `launchProfile()` starts one of two session Activities.
- `engine-overlay/java/javax/microedition/shell/SessionOneActivity.java` and `SessionTwoActivity.java`: each extends `MicroActivity`.
- `app/src/main/java/com/trg/j2mehub/runtime/SessionProcessManager.java`: persists two process-lane assignments.
- `tools/prepare_engine_hub_build.py`: declares both session Activities with separate Android process/task settings and patches the upstream Activity lifecycle.

### Official Android public SDK references
- [SurfaceControlViewHost](https://developer.android.com/reference/android/view/SurfaceControlViewHost) — public API added in API 30; embeds a View hierarchy in a SurfaceControl.
- [SurfaceControlViewHost.SurfacePackage](https://developer.android.com/reference/android/view/SurfaceControlViewHost.SurfacePackage) — package for a remote View hierarchy.
- [SurfaceView.setChildSurfacePackage](https://developer.android.com/reference/android/view/SurfaceView#setChildSurfacePackage(android.view.SurfaceControlViewHost.SurfacePackage)) — attaches the embedded hierarchy to the host SurfaceView.
- [DisplayManager.createVirtualDisplay](https://developer.android.com/reference/android/hardware/display/DisplayManager#createVirtualDisplay(java.lang.String,int,int,int,android.view.Surface,int)) — creates a virtual display whose content renders to an application-provided Surface; flags affect behavior and may require permissions.
- [ActivityOptions.setLaunchDisplayId](https://developer.android.com/reference/android/app/ActivityOptions#setLaunchDisplayId(int)) — selects a display for Activity launch, subject to display/feature eligibility; it is not a View-embedding API.

## Open questions before implementation approval

- Does the target Android 11/OEM build support the API 30 embedded Surface path reliably with interactive touch and accessibility?
- Can the engine's J2ME view/input/permission/audio lifecycle be extracted without relying on an Activity-owned window?
- Which APIs in the engine still assume a single global current `MicroActivity` after the first extraction?
- What is the memory cost of one worker process per live tab on the target phone?
- What fallback UX should Android API 21–29 use if the embedded Surface path is unavailable?
