# J2ME Hub Repository Rules

- This is a standalone J2ME Hub application. Do not reuse source code, patches, workflows, branding, release artifacts, or build history from J2ME ARMAGEDDON or RoleDeck.
- Follow ANALYZE → INVENTORY → PLAN → BACKUP → MODIFY → VALIDATE → TEST → DEBUG → COMPARE → DELIVER.
- Assign every trial a unique identifier; never reuse a failed trial number.
- Preserve profile records and JAR references through additive database migrations.
- Do not claim simultaneous multi-session support until per-account runtime isolation and device tests pass.
- Mandatory product architecture: exactly ONE J2ME Hub Activity/task and ONE J2ME Hub entry in Android Recent Apps. All game/account tabs must be rendered and switched inside the Hub's own view tree.
- Never create one top-level Android Activity/task per account tab. The current SessionOneActivity/SessionTwoActivity two-task prototype is rejected as the final tab architecture.
- Isolated worker processes are allowed only if they expose a hostable view/surface or an equivalent in-Hub rendering bridge; workers must not create their own Recent Apps cards.
- Closing a tab must not delete its saved profile, Game Vault JAR, RMS or game saves.
- Keep emulator-specific code behind J2meEngineBridge until a separately reviewed adapter is ready.
- Do not commit signing keys, credentials, private game archives, or user saves.

- J2ME Loader is a third-party engine candidate only. Keep it pinned as a submodule until its baseline build and license/dependency audit pass. Preserve all upstream copyright/license notices; never copy code from J2ME ARMAGEDDON or RoleDeck.
- Trial 1.1 must prove two isolated runtime lanes before increasing live-session capacity. Keep saved-account count separate from live-lane capacity.
