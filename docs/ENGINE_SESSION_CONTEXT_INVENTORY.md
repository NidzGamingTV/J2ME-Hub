# J2ME Engine Session-State Inventory

Date: 2026-12-24  
Engine revision: `4c6da8438d9226973820b3de902f35efc225d952`  
Status: Source inventory; no concurrent-session support is claimed  
Parent: [Issue #3](https://github.com/NidzGamingTV/J2ME-Hub/issues/3)

## Purpose

The user-facing target is one J2ME Hub Android task containing multiple account/game tabs. This inventory identifies process-wide state in the pinned J2ME Loader engine that must be addressed before multiple MIDlets can share a process or before independent workers can be embedded as views in one Hub Activity.

A separate game Activity per tab is not an acceptable UI solution. A new class loader for each game JAR is also not sufficient when J2ME API classes and their static fields are loaded by the shared parent app class loader.

## State ownership inventory

| Engine class / file | Observed field or behavior | Concurrency / isolation risk | Required owner and rule |
|---|---|---|---|
| `javax.microedition.shell.MidletThread` | Static `instance`, static `startAfterDestroy`; static `create`, `pauseApp`, `resumeApp`, `destroyApp`, `notifyDestroyed` | One MIDlet lifecycle can replace or destroy another; global restart handoff | Per-session MIDlet thread/controller; all lifecycle commands addressed by immutable session ID |
| `javax.microedition.lcdui.Display` | Static `instance`; static `EventQueue queue`; static pointer/touch settings; `getDisplay(MIDlet)` returns singleton | A second MIDlet can receive the first session's Display or replace its displayable | One Display per MIDlet/session; `getDisplay(midlet)` must resolve the owning SessionContext |
| `javax.microedition.lcdui.event.EventQueue` | Static `immediate` flag; queue owns a processing Thread and event list | Events from one game may be posted/consumed in another game's UI/lifecycle | Queue and event thread per SessionContext; stop/clear deterministically on close |
| `javax.microedition.util.ContextHolder` | Static display, VirtualKeyboard, weak current MicroActivity, vibration controller, resultListeners and vibrationEnabled | Callbacks/permission requests/file I/O can target whichever Activity/session most recently overwrote the global holder | Session context for input/display/vibration/data; a single Hub-owned HostBridge arbitrates Android permissions and Activity results by session ID |
| `javax.microedition.shell.AppClassLoader` | Static `instance`, `zipFile`, `dataDir`, `oldResDir`; constructor overwrites fields | Resource lookup and data operations may use the most recently created game's JAR or data folder | One loader/resource provider/data root per worker/session; if in one process, static APIs must route via caller-owned context |
| `javax.microedition.shell.MidletSystem` | Static `PROPERTY` Map; property lookups consult Display | Game system properties/command-line values leak or overwrite another game's values | Per-session property map, including command-line args and device-provided properties |
| `javax.microedition.rms.RecordStore` | Static `AndroidRecordStoreManager` instance | RMS lookups use whichever global AppClassLoader data directory is current | One RMS manager per session; bind the manager to an immutable profile-private root |
| `javax.microedition.rms.impl.AndroidRecordStoreManager` | Reads `AppClassLoader.getDataDir()` and `ContextHolder.openFileInput/openFileOutput/deleteFile` | Storage root depends on two static global holders | Inject the SessionContext's data/file store rather than querying global holders |
| `ru.playsoftware.j2meloader.config.Config` | Static emulator, data, configs, profiles, app and filesystem path strings; current Hub patch changes these through `setSessionRoot()` | Switching a static root to prepare a second profile can redirect first session's writes | Immutable `SessionPaths` passed to engine APIs; no live session may mutate a process-global current root |
| `javax.microedition.shell.MicroLoader` | Constructor reads global Config; calls static `Display.initDisplay()`; prepares cache, internal/external FS and app data; static `soundBank` | Creating a second loader can reset display state, clear shared cache or change global sound bank/filesystem paths | Per-session loader and resource preparation; cache and VFS ownership explicit |
| `javax.microedition.shell.MicroActivity` | Activity is current ContextHolder owner, calls `setContentView`, drives MIDlet pause/resume, and destroys the MIDlet in `onDestroy` | It is a top-level Android Activity window, not an embeddable game tab; lifecycle methods directly operate global MidletThread | Extract a non-Activity session host/view/lifecycle controller. Keep one Hub Activity as Android window and lifecycle owner |
| `javax.microedition.lcdui.Displayable` / `Canvas` | View creation, virtual size and displayable lifecycle feed Activity's container | Drawing, input and view ownership are coupled to the Activity container | Each session owns a view tree/canvas and renderer. Host switches surfaces without starting an Activity |
| `javax.microedition.shell.MicroLoader` sound/cache setup | Reads/writes cache, sound-bank and screenshot paths; can clear cache directories | Session initialization may delete or share another session's temporary state | Per-session cache directories; immutable shared assets only behind a proven read-only cache contract |
| Android callbacks via `ContextHolder` | Permission, result and external Activity requests call through current MicroActivity | Multiple sessions contend for a single Activity result/permission callback target | One Hub HostBridge routes callback tokens to the right session and rejects callbacks for closed sessions |

This table is a minimum inventory from source inspection. Continue searching all engine packages for static renderers, OpenGL state, audio players, timers, location/network services, file connections, keyboard state, thread-local/static locale/timezone, image/font caches and shared executors.

## Key file-level details

### `MidletThread.java`
- `instance` and `startAfterDestroy` are static.
- `notifyDestroyed()` consults `ContextHolder.getActivity()` and may execute the static restart handoff.
- `pauseApp()`, `resumeApp()` and `destroyApp()` target the single static instance.

### `Display.java` and `EventQueue.java`
- `Display.getDisplay(MIDlet)` returns a single static Display instance.
- `Display.queue` is static and starts processing in the Display class initializer.
- `Display.initDisplay()` resets the global Display instance.
- The event queue owns a processing thread. A session-aware event router must keep callbacks and Displayable state with the correct game.

### `ContextHolder.java`
- The current Activity is a static weak reference.
- View/display, VirtualKeyboard, vibration controller and activity-result listeners are static.
- File input/output/deletion routes through `AppClassLoader.getDataDir()`.
- Permission and startActivityForResult methods use the current MicroActivity.

### `AppClassLoader.java` / `RecordStore.java`
- The class loader holds static references to the current resource ZIP and data directory.
- RecordStore constructs one static AndroidRecordStoreManager, which reads through the global AppClassLoader and ContextHolder.
- Therefore, changing only Config's static session root is not enough for two live sessions in one process.

### `Config.java` / `MicroLoader.java`
- Config path getters return static roots.
- Hub's current build overlay adds `Config.setSessionRoot()`, which calls the existing global directory initializer.
- MicroLoader reads those roots, resets Display globally, clears its cache path and ensures filesystem/data directories. This is appropriate for a single session process but must be made context-aware for concurrent sessions in one process.

### Hub's current Android component setup
- `MainActivity.launchProfile()` starts SessionOneActivity or SessionTwoActivity.
- `tools/prepare_engine_hub_build.py` sets each Activity to its own named process and its own task affinity with `singleInstance`.
- Each activity extends MicroActivity and gets a separate Activity window.
- This does provide process separation, but it also creates separate top-level app tasks. It must be replaced as the tab UI. A process can remain isolated without owning a separate Activity/task if the engine UI is extracted as an embedded View/surface hosted by the Hub.

## SessionContext design contract

A future engine refactor should define an immutable session identity and explicit owned dependencies rather than consulting mutable static globals:

```text
SessionContext
  sessionId
  profileId
  SessionPaths
  MidletLifecycleController
  MidletPropertyStore
  SessionClassLoader / ResourceProvider
  SessionDisplay + SessionEventQueue
  SessionRecordStoreManager
  SessionFileSystem
  SessionInputController
  SessionAudioController
  SessionCallbackRouter
  SessionView / Renderer
```

Required lifecycle:
- `create(SessionSpec)` — allocate paths and state, verify ownership, do not start game code yet.
- `prepare()` — load converted game metadata/resources into the session owner.
- `start()` — instantiate one MIDlet and begin its lifecycle.
- `pause(reason)` / `resume(reason)` — deterministic, idempotent lifecycle transitions.
- `attachSurface(hostToken, displayMetrics)` / `detachSurface()` — hostable view/surface lifecycle; must not destroy the MIDlet merely because another tab becomes visible.
- `close()` — destroy only this MIDlet, stop its event/audio/timer workers, release its surface, close classloader resources and mark its session state closed.
- `crash(cause)` — close only this session, notify Hub and preserve other sessions.

No session may call a process-global `setCurrentSessionRoot()` to redirect another game's file operations. Session ownership must be passed through object references or a stable session dispatcher.

## Required tests before same-process concurrency is accepted

1. Start two MIDlets with the same Java class names; verify their application classes and resource ZIPs cannot collide.
2. Give both JARs a resource with the same path but different bytes; hash and compare each result.
3. Write unique RMS store names/values in both sessions; verify each list/get/set/delete affects only the owning profile.
4. Change a game property or command-line property in one MIDlet; verify the other is unchanged.
5. Post Canvas/key/touch events to one session; verify the other does not receive them.
6. Pause, resume and destroy one session; verify the other lifecycle continues.
7. Trigger permission/activity-result callbacks in one session; verify callback token/session mapping is correct.
8. Crash one MIDlet worker; verify other sessions remain alive and usable.
9. Close a session; assert event thread, audio, timers, file handles and resources are released.
10. Verify each profile's VFS, cache, screenshots and save writes remain inside its designated root.

These tests must exist in CI where deterministic. Two real games, process/session identity, Recent Apps presentation, memory/thermal behavior and OEM-specific surfaces still require physical-device verification.

## Explicit non-claims

- This inventory does not prove that multiple MIDlets work safely in one process.
- It does not prove that SurfaceControlViewHost works with the current upstream Activity without refactoring.
- It does not establish a 50-session concurrency target.
- It does not authorize deleting or migrating user data.
