# Trial 1.0 — Validation Report

Date: 2026-12-24

## Passed locally

- ZIP integrity check of the initial source package.
- Java-only profile model and validation rules compile with JDK 21.
- Direct smoke checks pass: valid profile accepted, blank name/game rejected, whitespace trimmed, and null normalized safely.
- Android manifest/resource XML files parse.
- Android CI workflow YAML parses.

## Not run / unverified

- Full Android Gradle build and JUnit task: pending GitHub Actions.
- Android lint: pending GitHub Actions.
- APK installation, profile persistence on device, and JAR picker behavior: not device-tested.
- Emulator integration, MIDlet launch, simultaneous sessions, and automation: not implemented in Trial 1.0.
