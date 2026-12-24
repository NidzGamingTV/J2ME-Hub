# Trial History

| Trial | Date | Scope | Status |
|---|---|---|---|
| 1.0 | 2026-12-24 | Standalone Android foundation, local account profiles, JAR URI attachment, engine boundary, unit tests, and GitHub Actions | Merged to main; GitHub Actions runs #16, #17 and #18 passed; user screenshot confirms three profiles with JAR linked; restart persistence and emulator execution remain unverified |
| 1.1 | 2026-12-24 | Pin J2ME Loader candidate, private JAR Game Vault, two-lane reservation model, and baseline engine CI | In progress; code and tests added; CI and engine baseline build pending; device vault test pending |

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
- Added private Game Vault with SHA-256 deduplication and schema v2 metadata.
- Added pure-Java two-lane reservation allocator and unit tests; this does not represent live game sessions.
- Device test of private Game Vault import is pending.
- Trial 1.1 debug uses a side-by-side package ID to avoid replacing Trial 1.0 signed with a different ephemeral CI debug key.
