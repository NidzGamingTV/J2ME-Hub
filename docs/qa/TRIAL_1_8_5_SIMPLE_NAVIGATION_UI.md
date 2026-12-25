# Trial 1.8.5 — Simple Navigation UI

## Scope

Reorganize the main application screen into four clear pages while preserving all existing features and the single Hub task / six isolated worker architecture.

- **Home:** summary counts and open game tabs with the embedded game surface.
- **Profiles:** searchable/sortable account library, add/import actions, compact account cards and a single Manage profile action menu.
- **Game Vault:** one-time JAR import/conversion, ready-state summary and visible Vault game list with details/maintenance actions.
- **Tools:** session capacity, storage usage, recovery, emergency stop, temporary-file cleanup, diagnostics and engine status.

The bottom navigation remains fixed. Pages are created once and switched by visibility rather than removing/recreating their content; this is deliberate so a live game SurfaceView is never detached merely because the user visits another page.

## Automated validation

| Check | Expected | Status |
|---|---|---|
| Existing JUnit suite | All existing data/runtime/Vault tests pass | CI |
| Hub-owned lint | Zero Hub-owned lint errors/warnings | CI |
| Android lint | Workflow completes and upstream findings remain separately tracked | CI |
| Integrated debug APK | Trial 1.8.5 side-by-side APK assembles | CI |

## Physical-device acceptance matrix

Do not mark a test passed without installing the Trial 1.8.5 APK on an Android device.

| Test | Expected | Status |
|---|---|---|
| Install Trial 1.8.5 | Installs side-by-side; Trial 1.3.0 and 1.8.4 app data remain untouched | NOT RUN |
| Open Home | Shows compact counts and active game tabs | NOT RUN |
| Navigate Home → Profiles → Vault → Tools → Home | Each page is clear, scrolls independently and navigation stays visible | NOT RUN |
| Open a game session, then switch pages | Same Hub task and live game surface remain attached; no duplicate worker starts | NOT RUN |
| Return Home after visiting other pages | Active tab and game surface are still present and usable | NOT RUN |
| Profiles page on narrow screen | Add/import/group/search/sort controls fit without clipping or horizontal scrolling | NOT RUN |
| Manage profile | All previously available profile actions remain accessible | NOT RUN |
| Search, sort, groups and pagination | Trial 1.8.3 behavior remains unchanged | NOT RUN |
| Game Vault page | Import, conversion, ready status, details and deletion protections work as before | NOT RUN |
| Tools page | Recovery, emergency stop, cleanup, diagnostics, storage and engine information remain accessible | NOT RUN |
| Rotate/recreate activity where supported | Page layout returns safely and running sessions recover as before | NOT RUN |
| Multi-session check | Up to six configured worker slots and one Hub Recent Apps task remain unchanged | NOT RUN |

## Release gates

- CI must pass unit tests, Hub-owned lint, Android lint task and integrated APK assembly.
- Keep Trial 1.3.0 as the known-good baseline and retain side-by-side package identity.
- Physical acceptance tests remain NOT RUN until verified on-device.
- No existing profile, Vault asset, RMS data, worker slot or feature may be removed by the UI reorganization.
