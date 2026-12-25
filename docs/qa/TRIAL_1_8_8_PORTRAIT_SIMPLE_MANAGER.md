# Trial 1.8.8 — Portrait Simple Account Manager

## Design direction

Use the user's two supplied reference screenshots as the visual direction: one concise account-management screen and one dedicated game screen with a horizontal tab strip. Adapt both for portrait phones rather than copying the landscape layout.

## Implemented UI

- Lock the Hub launcher/account-manager Activity to portrait.
- Inflate only the account manager at cold start; build Game Vault and Memory/Tools pages on first visit.
- Replace the initial dashboard experience with the account list as the first screen.
- Show compact counters for saved accounts, open tabs and allocated workers.
- Show five compact top actions: Setup, Memory, Proxy, Add and Delete.
- Setup opens Game Vault; Memory opens Tools and storage/session diagnostics.
- Proxy remains visible to match the reference, but it must state clearly that proxy routing is not implemented. It must not silently apply a proxy.
- Add a checkbox to every account row. Delete only acts on checked profiles and requires confirmation.
- Keep compact per-account Proxy, Open/Launch and Close/Closed actions. Advanced actions remain available by tapping the account title or long-pressing the row.
- Keep search, group filtering, sorting, pagination, profile settings, macros, reminders, backups and Game Vault behavior.
- Maximize shows the selected game surface with its horizontal tab strip; minimize returns to the portrait account list without closing the worker.

## Automated validation

| Check | Expected | Status |
|---|---|---|
| Existing JVM unit tests | All existing tests pass | CI |
| GameTabController regression suite | Lazy restore and maximize/minimize behaviors remain intact | CI |
| Hub-owned source lint | No new Hub-owned lint warnings/errors | CI |
| Android lint | Workflow completes successfully | CI |
| Integrated APK assembly | Trial 1.8.8 side-by-side debug APK | CI |
| Manifest orientation | Hub launcher Activity is portrait | CI/source validation |

## Physical-device acceptance matrix

Install Trial 1.8.8 side-by-side with Trial 1.8.7 and keep earlier known-good trials installed. Do not clear app data.

| Test | Expected | Status |
|---|---|---|
| Fresh launch on portrait phone | Account manager is the first screen, remains portrait, and does not inflate Vault/Tools pages in advance | NOT RUN |
| Narrow phone width (320–360 dp) | Toolbar labels and account row actions fit without clipping or horizontal overflow | NOT RUN |
| Account list with 100+ profiles | Scrolling and 20-item pagination remain responsive | NOT RUN |
| Search, sort and group filter | Existing results and ordering remain correct | NOT RUN |
| Setup button | Opens Game Vault; Accounts button returns to the profile list | NOT RUN |
| Memory button | Opens Tools/storage/session information; Accounts returns to list | NOT RUN |
| Proxy top button and per-profile button | Shows the explicit not-implemented notice and applies no proxy | NOT RUN |
| Add button | Creates a profile and refreshes account counter/list | NOT RUN |
| Select one or more accounts | Checkboxes and Delete (N) counter stay synchronized | NOT RUN |
| Delete selected accounts | Only selected profiles are removed; Game Vault source/conversion files used by remaining profiles are preserved | NOT RUN |
| Per-account Open/Launch | Only the selected profile is opened/maximized | NOT RUN |
| Per-account Close | Only that profile tab/worker is closed | NOT RUN |
| Advanced actions on account title/long-press | Game settings, backup, macros, reminder, change game and remove profile remain available | NOT RUN |

| Minimize a live game | Returns to account list; worker remains alive where Android permits | NOT RUN |
| Maximize a different tab | Shows only the selected game's surface and keeps tab switching functional | NOT RUN |
| Cold restart with 12+ saved-open tabs | Account manager appears promptly; game surfaces are restored only on demand | NOT RUN |
| One Hub Recent Apps task | All game tabs remain within the single Hub task | NOT RUN |
| Existing 12+ concurrent sessions | Session count and switching remain stable; no cross-profile save/config mix | NOT RUN |
| Per-game orientation preference | Game orientation settings continue to work independently of the portrait Hub manager | NOT RUN |

## Honest limitations

- Proxy controls are visual entry points only in Trial 1.8.8; no proxy routing, credential storage or traffic interception is implemented.
- The Hub account manager is locked to portrait. A game worker may still follow its own per-profile orientation setting.
- CI success proves automated checks and APK assembly only. Portrait clipping, actual device ANR behavior, 12+ live sessions and background worker continuity require physical-device testing.
