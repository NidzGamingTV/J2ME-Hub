# Trial 1.1 — Two-Lane Runtime Prototype

Date: 2026-12-24  
Base: Trial 1.0 merged to `main` at `d72a5e8328c240ec19eeb2c1c88e5b9632d98158`.

## Objective

Connect a real J2ME engine to the standalone J2ME Hub app without importing code or history from J2ME ARMAGEDDON or RoleDeck. Prove two concurrent, isolated sessions before increasing the number of runtime lanes.

## Engine source

J2ME Loader is pinned as a Git submodule at `engine/J2ME-Loader`, upstream commit `4c6da8438d9226973820b3de902f35efc225d952`. Its own build is validated separately by `.github/workflows/engine-candidate-ci.yml`. This engine-only APK is a baseline artifact, not a J2ME Hub release.

## Test-install compatibility

The Trial 1.0 APK was signed by the ephemeral GitHub runner debug key. A fresh GitHub runner produces a different debug certificate, so a Trial 1.1 APK signed on a new runner cannot safely update that installation. To protect the three profiles already stored in Trial 1.0, Trial 1.1 debug is built with the side-by-side package ID `com.trg.j2mehub.trial11`; the old app and its data remain untouched. A future same-package update/release requires a stable signing key managed outside the repository.

## Implemented source changes

- App-private Game Vault with JAR archive validation, SHA-256 content addressing, deduplication, and a 256 MB import cap.
- Account database v2 additive migration storing private Game Vault metadata while retaining the existing URI.
- Two-lane reservation pool with unit tests for duplicate assignment prevention, capacity limit, and release ownership.

## Planned work

1. **Managed Game Vault:** import a JAR once into app-private storage, verify the archive, calculate SHA-256, deduplicate identical game files, and retain the source filename/content type. A profile links to an immutable Game Vault ID rather than depending only on a user-selected external URI.
2. **Per-account runtime data:** create private paths for RMS, configuration, virtual filesystem, cache and session recovery. Shared immutable converted game assets may be reused only after the engine is proven not to mutate them.
3. **Two isolated process lanes:** add two Android session components with distinct process names. Each lane hosts at most one live MIDlet. The Hub process owns account metadata and assigns profiles to available lanes.
4. **Instant switching:** preserve a background MIDlet only during an explicit Hub/session switch when the engine supports it. Normal Android backgrounding, calls, process reclamation and low-memory events must still be handled.
5. **Isolation tests:** launch two different profiles/JARs, verify no same-name resource crossover, verify RMS and filesystem privacy, close one lane without killing the other, and measure process RAM/CPU/thermal behavior.
6. **Measured capacity:** only after the two-lane tests pass, consider adding more fixed process lanes. Saved profiles remain unlimited; no 50-session live concurrency claim is made.

## Current implementation status

- The source now wires the pinned J2ME Loader module into the Hub APK at build time.
- The Hub has a profile Launch/Resume action that converts the private Game Vault JAR inside a profile-specific session root.
- Two separate process components are declared and selected by a persisted lane manager.
- The build overlay adds a profile-specific Config root and an app-switch keep-alive path.
- No two-account device test has yet been passed. The current CI result must be read before the integrated APK is released.

## Acceptance criteria

- The Hub stores multiple imported JARs without requiring the original external file to remain accessible.
- Duplicate JAR imports resolve to one immutable Game Vault asset.
- Two profiles can launch different games simultaneously in distinct PIDs.
- Account A cannot read or overwrite Account B's RMS, resources, or virtual filesystem.
- Switching profiles preserves the existing live session when possible and does not trigger an unintended logout/restart.
- Closing or crashing one session leaves the other session usable.
- The debug APK, test results, logs, and upstream source revision are recorded for each trial.

## Explicitly not included

- Fifty simultaneous live game processes.
- Auto farming, macro input, anti-cheat or game-rule bypass.
- Automatic credential replay before reliable, game-supported login hooks exist.
