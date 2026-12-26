# Trial 1.8.9 — Tab Performance and Portrait Stability

## Reported problems addressed

- Portrait account/game screen still felt crowded and the game viewport lost too much height.
- Switching among 12+ tabs became slow.
- More settings/render work was sent to sessions than was required for a simple tab switch.
- Some background sessions appeared to be interrupted when another worker was brought to the foreground.

## Changes

- Replace the tab strip's remove-all/recreate behavior with stable per-profile tab views. Only added/closed/reordered tabs are structurally changed; selecting a tab only changes the active styling and scroll position.
- Combine the Accounts/Minimize control and horizontal tab strip into one compact row in the dedicated game screen. Hide the tab strip from the minimized account manager; opening a profile row enters the game view.
- Keep the portrait-first account manager compact with tighter profile rows and action buttons.
- Update only the worker leaving the foreground and the worker entering it. Do not scan all tabs and broadcast updated settings on every tab-strip refresh.
- Cache each worker's effective settings state by profile, worker generation, settings JSON and foreground/background state. Repeated identical refreshes do not rebroadcast settings.
- Remove repeated pause broadcasts from surface refresh. A pause is sent only by an explicit per-profile pause action.
- Cap background Canvas rendering at 15 FPS; the MIDlet worker remains running and the keep-alive lifecycle guard remains enabled.
- Keep the Hub task portrait. Embedded worker Activity orientation requests are ignored so a game's per-profile orientation cannot rotate or relayout the whole single-task Hub.
- Keep the original 32 isolated worker identities, lazy tab restoration, one Hub task, Game Vault and per-profile config/RMS roots.

## Automated validation

| Check | Expected | Status |
|---|---|---|
| Existing JVM test suite | All existing tests pass | PASS — CI #228 `:app:testOpenDebugUnitTest` |
| SessionRenderPolicy tests | Foreground FPS, 15 FPS background cap, and state-change dispatch key | PASS — included in CI #228 unit-test task |
| TabController tests | Open/select/close/maximize/minimize and restore remain stable | PASS — included in CI #228 unit-test task |
| Android lint | Gradle lint analysis/report task completes | PASS — CI #228; upstream lint report generated separately |
| Hub-owned source lint | Zero Hub-owned errors/warnings | PASS — CI #228; 0 errors, 0 warnings |
| Integrated debug APK | Trial 1.8.9 side-by-side APK assembles | PASS — CI #228; artifact 17880971855 |
| Generated manifest | Launcher remains portrait and workers remain process-isolated | PASS — CI #228 manifest gate; 32 unique worker processes |

## Physical-device acceptance matrix

Test on the same device and game JARs that showed the problem. Keep Trial 1.8.8 and earlier known-good versions installed; do not clear app data.

| Test | Expected | Status |
|---|---|---|
| Fresh launch with 12+ previously open tabs | Account manager appears without rebuilding all game surfaces | NOT RUN |
| Portrait layout at 320–360 dp width | Toolbar, counters and account actions remain within screen width; no clipped/overlapping controls | NOT RUN |
| Open/maximize a game | One compact top row contains Accounts/Minimize control and horizontally scrollable tabs; game uses the remaining screen area | NOT RUN |
| Minimize back to account manager | Tab strip and active display surface are hidden/detached; the background worker remains alive and the account manager shows only account rows/actions | NOT RUN |
| Reopen a background account row | Reattaches the existing worker without a duplicate process; foreground FPS/settings are restored after SURFACE_READY; delayed background commands with an older revision are ignored | NOT RUN |
| Minimize/switch before SURFACE_READY | A late-arriving worker surface is immediately placed in background mode and its remote display host is released; no off-screen host remains allocated | NOT RUN |
| Switch between 12+ already-running tabs | Existing tabs switch without starting duplicate workers or rebuilding tab views; the selected worker reattaches its display surface while inactive worker processes remain alive | NOT RUN |
| Switch A → B → C → A repeatedly | Other game sessions continue; no unexpected pause, relaunch, reconnect or loss of game state | NOT RUN |
| Background session behavior | Inactive Canvas rendering is capped at 15 FPS; MIDlet thread is not explicitly paused; worker host is released; selecting it restores foreground FPS after reattach | NOT RUN |
| Explicit pause/resume | Only the selected profile receives the user's pause/resume command | NOT RUN |
| Profile orientation settings | Worker Activity requests do not rotate the portrait Hub task or recreate other workers | NOT RUN |
| Portrait/landscape-sensitive game | Record whether the game viewport remains correctly fitted inside the portrait Hub | NOT RUN |
| Close one tab | Only that profile worker is closed; other tabs and RMS data remain | NOT RUN |
| Minimize/maximize a tab | Returning to Accounts does not close background workers; reopening a tab restores its existing session where Android kept it alive | NOT RUN |
| Cold close and reopen Hub | Tab labels restore lazily; workers are resumed only when the corresponding tab is selected | NOT RUN |
| 12+ concurrent sessions for 15 minutes | No ANR; record memory, battery/thermal behavior and any session interruptions | NOT RUN |
| Single Recent Apps task | Hub and embedded games remain one Hub task/card | NOT RUN |

## Limits and interpretation

- The 32-worker pool is a configured architecture maximum, not a guarantee that any phone can run 32 games.
- A 15 FPS background cap reduces drawing load but can slow game logic in games that couple their game loop directly to Canvas repaint calls. Confirm the target game's background farming behavior on-device. Inactive SurfaceViews are not kept full-size to conserve graphics memory; worker liveness is independent of whether a display surface is attached.
- Android may still kill background processes under memory pressure, battery policy or thermal pressure.
- Per-profile orientation is stored, but embedded workers no longer request a separate Activity orientation because all workers share one Hub task. Game viewport fitting must be checked against the actual JAR before release.
- CI success proves unit tests, lint and APK assembly, not real 12+ session continuity or device performance.
