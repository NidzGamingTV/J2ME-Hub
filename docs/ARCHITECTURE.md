# Architecture — Trial 1.0

## Current layers

1. **Account UI** — native Android profile creation, listing, JAR linking, and removal.
2. **Profile storage** — local SQLite database storing a label, game title, IGN, JAR content URI, and creation time.
3. **Engine boundary** — J2meEngineBridge keeps emulator-specific runtime calls out of the account UI. The pending adapter reports unavailable until a concrete implementation is connected.

## Planned session model

Every account session must own an isolated runtime context: MIDlet lifecycle, class loader/static state, RMS/RecordStore namespace, configuration, resource paths, display state, and input state. Shared immutable assets may be cached only when ownership and lifetime are safe.

Instant switching means the outgoing session remains alive when supported by the engine and device. A saved profile is not automatically a live session.

## Engine integration gate

Before enabling game launch or background sessions:

- Inspect the chosen emulator engine's Activity, MIDlet lifecycle, class loader, RMS, resources, and process ownership.
- Decide whether multiple MIDlets can coexist safely in one Android process. Use process isolation if static state or global registries collide.
- Add a concrete engine adapter and test JAR fixture.
- Verify two accounts with different RMS data and game resources cannot see each other's state.
- Measure RAM, CPU, frame pacing, and reconnect behavior on target hardware before setting any concurrency limit.

## Automation gate

Reconnect, resume, and auto-login remain disabled until the integrated engine and game expose reliable lifecycle/network hooks. The app must not silently replay credentials or assume a disconnected session can be recovered.


## Engine integration findings

A separate source-inspection spike is recorded in [ENGINE_INTEGRATION_SPIKE.md](ENGINE_INTEGRATION_SPIKE.md). It found process-scoped static singleton state in the J2ME Loader candidate (MIDlet thread, Display/event queue, ContextHolder, AppClassLoader and MIDlet system properties). For that reason, running multiple MIDlets in the same engine process is not considered safe. The proposed first runtime prototype uses two isolated Android process lanes, each with a per-account converted-game/resource/RMS/data directory. The upstream virtual filesystem root is also emulator-wide and must be made profile-private before multi-account testing.

The candidate has not been copied into this repository yet. The upstream commit and file-level license obligations must be pinned and reviewed before integration.


## Trial 1.1 additions

### Private Game Vault

A user-selected JAR is streamed into app-private `files/game-vault/`, size-limited to 256 MB, checked as a readable JAR/ZIP archive, and named by its SHA-256 digest. Identical content is stored once. The profile schema records both the source URI and immutable private vault path, plus hash, source display name, and byte size. Schema v1 upgrades add these columns without dropping existing profiles.

### Runtime lane reservation

`SessionLanePool` reserves a profile to one of two planned lanes and prevents duplicate profile assignment. It is a pure allocator only; no process or MIDlet is started. The two Android process components, Binder/Intent contract, engine lifecycle bridge, and profile-isolated virtual filesystem still need implementation and validation.


## Trial 1.1 runtime implementation

- The Android build overlays Hub Java and resources into the pinned J2ME Loader app module at build time. The upstream submodule commit stays fixed; the overlay is generated only in the build working tree.
- `HubEngineInstaller` uses the upstream installer to convert a Game Vault JAR inside that profile's private session root, then writes the default per-game configuration only if it does not exist.
- Two manifest components, `SessionOneActivity` and `SessionTwoActivity`, run in distinct Android processes (`:hub_session_one`, `:hub_session_two`). Each intent carries a profile ID, MIDlet directory, session root, and keep-alive flag.
- `SessionProcessManager` persists lane-to-profile assignments and reconciles stale assignments against the process list. A session exit broadcast releases its reservation.
- During an app-initiated switch, `MicroActivity.onPause()` skips MIDlet pause only when the Hub keep-alive flag is set. Normal Android process reclamation can still terminate a background session.

These are implementation hooks, not evidence of stable multi-login operation. The actual two-game concurrent launch, RMS/resource isolation, game network continuity, and device resource use remain unverified until device testing.
