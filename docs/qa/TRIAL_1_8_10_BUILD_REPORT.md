# Trial 1.8.10 — Build Verification

## Build identity
- Repository: `NidzGamingTV/J2ME-Hub`
- Feature branch: `fix/trial-1.8.10-worker-liveness-simple-ui`
- Pull request: [#26](https://github.com/NidzGamingTV/J2ME-Hub/pull/26)
- Source commit used by this CI build: `578f3a9f376b88dc34282b075818da49ee21b960`
- CI run: [#232 — success](https://github.com/NidzGamingTV/J2ME-Hub/actions/runs/51895165115)

## Automated validation — PASS
- Android SDK/JDK setup completed.
- Pinned engine overlay preparation completed.
- All 32 worker Activity templates were checked for monotonic settings revision, background SurfaceControlViewHost release, and keep-alive service start/stop hooks.
- `:app:testOpenDebugUnitTest` completed successfully.
- `:app:lintOpenDebug` completed successfully.
- `:app:assembleOpenDebug` completed successfully.
- Hub-owned lint gate passed with **0 errors and 0 warnings**.
- GitHub Actions reported `BUILD SUCCESSFUL in 2m 53s`.
- The upstream J2ME Loader native C/C++ build emitted existing compiler warnings; the separate Hub-owned lint gate remained clean.

## CI artifact
- Artifact name: `J2ME-Hub-Trial-1.8.10-worker-liveness-simple-ui-debug`
- Artifact ID: `17891610976`
- Artifact ZIP size: `21,258,737 bytes`
- Artifact ZIP SHA-256: `57983ce41a1894dc295d2af62d45954d0dfc9e55da8ca2520f018e3e61a87a81`
- APK filename: `J2ME_Hub-0.8.0-trial1.8.10-open-debug.apk`
- APK size: `22,837,901 bytes`
- APK SHA-256: `d47bb186d950cd0692b3297a1cacfef2411bacda44a69b0eac7da8c6b70501b9`
- Package: `com.trg.j2mehub.trial1810`
- Version code: `21`
- Version name: `0.8.0-trial1.8.10-open`
- Build type: debuggable side-by-side test build; not a production release.

## Compiled APK inspection — PASS
- APK and artifact ZIP extracted; both ZIP integrity checks report no errors.
- Manifest confirms Hub launcher is `singleTask` and portrait.
- Exactly 32 worker Activity entries have unique process names.
- Exactly 32 matching nested keep-alive services are declared in those same worker processes.
- Each keep-alive service uses the `specialUse` foreground-service type and contains the required subtype property.
- `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` and `POST_NOTIFICATIONS` permissions are present.
- 21 DEX files are packaged.
- Native ABIs: `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`.
- `jarsigner -verify` exited successfully and signing metadata files are present. The tool emitted JarInputStream ordering warnings; `apksigner` was unavailable, so Android v2/v3 signature verification is not independently claimed.

## Physical-device validation — NOT RUN
- Install/launch and portrait-screen fit on the user's handset or VMOS Cloud device.
- Rapid switching across 12+ simultaneously running game sessions.
- Background farming continuity and per-profile game-loop speed on the actual JARs.
- Foreground keep-alive service behavior under Android/OEM memory and battery policy.
- Tab process-kill recovery and SurfacePackage detach/reattach timing.
- Touch/key input after reattachment.
- 15-minute memory, thermal, battery and ANR soak.

A foreground service raises a worker process's importance but cannot guarantee Android or OEM firmware will never terminate a process. CI success and compiled-manifest inspection are not proof of real-device session continuity.
