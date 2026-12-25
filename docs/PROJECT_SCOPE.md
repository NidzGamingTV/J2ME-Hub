# J2ME Hub — Independent Project Scope

J2ME Hub is a new, standalone Android application. It is not a renamed build, fork, patch set, or continuation of J2ME ARMAGEDDON or RoleDeck. Those apps retain their own repositories, source trees, and release histories.

## Confirmed decisions

- Save and manage 50+ account profiles.
- Hybrid multi-session architecture with six fixed isolated worker lanes in the current trial. The Hub does not automatically reduce the number of available lanes based on RAM, battery-saver, or thermal readings; the Android system and actual device stability remain limiting factors.
- Instant tab switching for sessions that can safely remain alive.
- Basic reconnect, resume, and auto-login only where reliable engine/game hooks exist.
- Modern minimalist interface.

## Current scope boundary

Trial 1.0 provides profile management and per-profile JAR linking only. It does not include an emulator runtime. J2ME Loader upstream may be evaluated as an independent open-source engine option, but it is not the source base of J2ME ARMAGEDDON or RoleDeck and no upstream code is copied into Trial 1.0.

Each session must isolate MIDlet lifecycle, class loading/static state, RMS/RecordStore, configuration, resource paths, display, and input. Instant switching is not considered complete until two or more sessions are proven not to leak state.
