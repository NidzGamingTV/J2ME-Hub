# Trial 1.8.4 — Central Game Vault Pre-Conversion Acceptance

## Release identity and baseline safety

- Release identity: Trial 1.8.4, version `0.8.0-trial1.8.4`, package suffix `.trial184`.
- Baseline: Trial 1.3.0 (user-confirmed two running games inside one J2ME Hub Recent Apps task).
- Install side-by-side. Do not uninstall Trial 1.3.0 or Trial 1.8.3.
- Embedded multi-session hosting requires Android 11 / API 30 or newer.
- Six isolated worker slots remain the configured software maximum.

## New Game Vault workflow

1. Import a `.jar` once in the central Game Vault.
2. Validate the JAR, compute SHA-256 and deduplicate the source archive.
3. Convert the JAR once into a hash-scoped prepared Vault directory containing `converted.dex`, `res.jar`, `converted.dex.conf`, and optional icon.
4. Save Vault metadata (SHA-256, source filename, title, vendor, version and converted engine path).
5. Browse the Vault and select a ready converted game when creating a profile, or change the game assigned to an existing profile.
6. At profile launch, point the worker directly at the immutable converted application directory in Game Vault. Do not copy converted files or run JAR dex conversion again for an already-prepared Vault entry.
7. Create/retain each profile's own J2ME configuration, shader/soundbank and RMS/data directories beneath its session root.
8. Optimized DEX cache is keyed by Hub app version, profile-root ID and Vault SHA-256. A profile restart can reuse its cache; other profiles never clear or overwrite it.

Older profiles that already have a raw JAR in Game Vault are migrated lazily: the first launch converts that hash into the central Vault; subsequent profiles using the same JAR reuse the prepared game.

## Implemented modules retained from previous trials

- One Hub task with six isolated worker processes and embedded game tabs.
- Unlimited saved profile library with search by account/game/IGN/group, group filtering and four sort modes.
- 20-profile pagination.
- Per-profile FPS, render scale, keypad opacity, orientation, keep-awake and key mapping.
- Pause/resume, recovery, emergency stop, profile backup/restore, macros, reminder and diagnostics.

## Automated test matrix

| Check | Expected | Status |
|---|---|---|
| VaultGameTest | Ready/unconverted status and app path validation | CI |
| AccountProfileRulesTest | Profile validation and existing profile labels | CI |
| ProfileLibraryQueryTest | Search, group filters and sort modes preserved | CI |
| SessionLanePoolTest | Six unique worker slots and seventh-slot rejection | CI |
| Android lint | No Hub-owned lint warnings/errors | CI |
| Integrated APK assembly | Trial 1.8.4 debug APK | CI |

## Physical-device acceptance matrix

Do not mark an item passed without installing Trial 1.8.4 and performing the action on an Android device.

| Test | Expected | Status |
|---|---|---|
| Install Trial 1.8.4 side-by-side with Trial 1.3.0 | Both install; baseline app data remains intact | NOT RUN |
| Import a new JAR into Game Vault | Source JAR appears once with SHA-256 metadata | NOT RUN |
| Convert the imported JAR | One converted entry appears as Ready in Vault | NOT RUN |
| Import the identical JAR again | One source asset and one converted entry remain | NOT RUN |
| Create a new profile and choose a Vault game | Profile is linked to selected ready Vault entry | NOT RUN |
| Create a second profile with the same Vault game | Same Vault SHA is referenced; no second conversion is created | NOT RUN |
| Launch first profile | Its private worker starts and its own RMS/config path is used | NOT RUN |
| Launch second profile with same game | Reads the same immutable Vault conversion directly; no dex conversion or converted-file copy | NOT RUN |
| Compare first and second profile RMS/config | Each profile's saves and settings remain isolated despite sharing read-only game assets | NOT RUN |
| Launch profiles A and B with the same Vault game concurrently | Separate optimized DEX cache directories; launching B does not delete A's cache | NOT RUN |
| Restart profile A with same Vault game | Existing profile/version/game DEX cache is reused; no second copy occurs | NOT RUN |
| Change a profile to another Vault game | Worker closes cleanly; RMS remains; new Vault game is selected | NOT RUN |
| Select a game that still needs conversion | It is not offered in the ready-game picker | NOT RUN |
| Launch a legacy raw-JAR profile | One-time Vault conversion occurs; next launch reuses it | NOT RUN |
| Browse Vault after app restart | Source JAR, converted metadata and Ready status persist | NOT RUN |
| Delete a Vault game assigned to a profile | Delete is refused with the assigned profile identified | NOT RUN |
| Delete an unassigned Vault game | Its source and converted files are removed only when no worker is reserved | NOT RUN |
| Clean temporary Vault files | Stale temporary files are removed; valid source and converted games remain | NOT RUN |
| Launch 2–6 profiles and inspect Recent Apps | One J2ME Hub task/card remains; profile workers remain separate | NOT RUN |
| Time one launch using an already-converted Vault game | Record measured launch time; no dex conversion and no converted-file copy occur | NOT RUN |
| Restart app and reopen existing profiles | Profile library, Vault links and RMS data remain intact | NOT RUN |

## Release gates

- CI must pass unit tests, Android lint, Hub-owned lint gate and integrated APK assembly.
- Physical-device tests remain NOT RUN until the user performs them.
- The six-worker maximum and single-Hub Recent Apps behavior must remain unchanged.
- Valid unassigned Game Vault entries must never be removed by temporary-file cleanup.
- Preserve Trial 1.3.0 as the known-good baseline and keep all trials side-by-side.
