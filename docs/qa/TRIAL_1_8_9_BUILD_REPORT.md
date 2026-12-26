# Trial 1.8.9 — Build and Verification Report

## Build identity

- Repository: `NidzGamingTV/J2ME-Hub`
- PR: [#25 — Trial 1.8.9 Tab Performance and Portrait](https://github.com/NidzGamingTV/J2ME-Hub/pull/25)
- Source commit used for the CI build: `d5b39a86abe1e7654ef7a4ba683f49f45e8b31cf`
- CI run: [#228 — success](https://github.com/NidzGamingTV/J2ME-Hub/actions/runs/51868318296)
- Artifact: `J2ME-Hub-Trial-1.8.9-tab-performance-portrait-debug`
- Artifact ID: `17880971855`
- APK filename: `J2ME_Hub-0.8.0-trial1.8.9-open-debug.apk`
- Package: `com.trg.j2mehub.trial189`
- Version code: `20`
- Version name: `0.8.0-trial1.8.9-open`
- Size: `22,829,409 bytes` (approximately 21.8 MiB)
- SHA-256: `e97f6368d4593a0f205440d059f0454b080ad65e70af66b396bb1cfb35953d5c`

## Automated validation — PASS

- Checkout of J2ME Hub and pinned engine submodule.
- JDK 21 and Android SDK setup.
- Required Android SDK/NDK packages installed.
- Engine integration overlay prepared successfully for the 32 worker Activity variants.
- Pinned Gradle wrapper verification.
- `:app:testOpenDebugUnitTest` completed successfully.
- `:app:lintOpenDebug` completed and generated the upstream lint report.
- `:app:assembleOpenDebug` completed successfully.
- Hub-owned source lint gate passed with **0 errors and 0 warnings**.
- APK artifact upload succeeded.

The Gradle lint configuration separates upstream engine lint debt from the Hub-owned source gate. The zero-warning result applies to Hub-owned source; review the upstream lint report separately.

## Local artifact verification — PASS

- CI artifact ZIP extracted successfully.
- APK ZIP integrity check passed with no corrupt entries.
- JAR signature verification reported `jar verified`.
- Compiled manifest confirms package `com.trg.j2mehub.trial189`, version code `20`, version name `0.8.0-trial1.8.9-open`.
- Compiled manifest confirms the Hub launcher is `singleTask` and portrait.
- Compiled manifest contains 32 uniquely named isolated worker Activity processes.

## Physical-device validation — NOT RUN

No connected Android handset or VMOS test device was available to this build runner. The following therefore remain unverified:

- Launch/install on the user's Android device.
- Restore account manager after cold close/reopen.
- 12+ live tabs switching latency and UI responsiveness.
- Background MIDlet continuity while other tabs are selected.
- Actual background farming cadence with the 15 FPS Canvas cap.
- SurfacePackage detach/reattach timing and stale-command race behavior on-device.
- Portrait viewport fit and touch/key input after reattach.
- Memory, thermal, battery and ANR behavior over a 15-minute multi-session run.

This is a **debug test build**, not a production/release-signed build. Keep Trial 1.8.8 and other known-good installs/data intact for side-by-side testing. Do not treat the CI pass as proof of real-device 12+ session performance.
