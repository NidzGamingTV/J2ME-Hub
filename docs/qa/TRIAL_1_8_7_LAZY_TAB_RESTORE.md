# Trial 1.8.7 — Lazy Tab Restore and Maximize/Minimize

## Scope

Fix cold-start freezes when many tabs were open by restoring tab metadata without eagerly creating all game surfaces or starting all recoverable workers.

- Restore the saved tab order and selected profile as lightweight Hub UI state.
- Do not create SurfaceViews for every restored tab during Hub startup.
- Do not automatically relaunch every profile in the recovery registry from Activity.onResume().
- Create/prepare a game surface only when the user selects or resumes that tab.
- Coalesce duplicate requests while a selected tab's SurfaceView is waiting for its first valid size/host token.
- Maximize one selected tab into the full available game area; minimize returns to Hub while leaving the tab/profile data intact.
- Keep inactive worker processes isolated. They may continue in the background; their FPS target is lowered by the existing foreground/background policy.
- Preserve the single Hub launcher task and 32 worker process identities.

## Automated validation

| Check | Expected | Status |
|---|---|---|
| GameTabController tests | Open tabs default to minimized; one tab maximizes; minimize retains tabs; closing maximized tab returns to Hub | CI |
| Lazy startup source review | No per-tab SurfaceView creation loop in renderScreen() | CI review |
| Recovery source review | onResume() reconciles process state but does not launch every recoverable profile | CI review |
| Duplicate surface callback protection | A profile has at most one pending surface start and one worker preparation | CI + source review |
| 32 worker allocator and manifest | Trial 1.8.6 32-process pool remains unchanged | CI |
| Android lint and Hub lint | No new Hub-owned lint findings | CI |
| Integrated debug APK | Side-by-side Trial 1.8.7 APK assembles | CI |

## Physical-device acceptance matrix

Install Trial 1.8.7 beside Trial 1.8.6. Do not uninstall the known-good Trial 1.3.0 / 1.8.6 baselines or clear app data.

| Test | Expected | Status |
|---|---|---|
| Cold start with 12+ saved-open tabs | Hub reaches the Profiles/Home screen without preparing one surface per tab | NOT RUN |
| Cold start timing | Record time to usable Hub UI; no repeated "Preparing Hub game surface" message for every restored tab | NOT RUN |
| Open one restored tab | Only the selected profile's surface is created/attached; that game opens full-screen | NOT RUN |
| Switch between existing tabs | Selected tab is maximized; other worker sessions remain isolated and are not shown in the Hub | NOT RUN |
| Minimize active tab | Returns to the Hub; selected tab remains in tab strip and its worker is not closed | NOT RUN |
| Maximize a minimized tab | Reattaches/reuses that profile's worker without starting a duplicate process or clearing RMS | NOT RUN |
| Minimize and maximize repeatedly | No duplicate workers, repeated surface preparation loops, or cross-profile surface mixing | NOT RUN |
| Close one tab | Only the selected profile session closes; other tabs and saved profiles remain intact | NOT RUN |
| Reopen Hub after force-stop/task removal | Saved tab labels return quickly; workers resume only when their tabs are selected | NOT RUN |
| Background session stability | Minimized workers continue as Android allows; record any Android process kills and verify clean recovery | NOT RUN |
| Profile A/B isolation | RMS, settings, keymaps, macros and session roots stay profile-specific | NOT RUN |
| One Hub Recent Apps task | Hub and all embedded tabs continue to appear as one Hub task/card | NOT RUN |
| 7–12 concurrent sessions | Confirm the previously working 12+ session behavior remains stable while switching/maximizing/minimizing | NOT RUN |

## Honest limitations

- A cold-start after Android has killed the app's worker processes restores tab records, not a guarantee that game execution continued while the app was closed. Selecting a tab starts or reattaches only that profile.
- When the Hub is minimized but the process remains alive, already-running workers can continue in their isolated processes. Android may still kill background workers under memory pressure or battery policies.
- Physical-device tests are release gates. CI success alone does not prove ANR-free cold restart, background execution, surface continuity, or 12+ session stability.
