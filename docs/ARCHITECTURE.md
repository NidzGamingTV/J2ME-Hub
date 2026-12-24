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
