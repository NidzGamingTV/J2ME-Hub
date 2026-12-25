package com.trg.j2mehub.runtime;

/** One key down/up event recorded relative to a macro's start time. */
public final class MacroEvent {
    public final int keyCode;
    public final int action;
    public final long downOffsetMs;
    public final long eventOffsetMs;

    public MacroEvent(int keyCode, int action, long downOffsetMs, long eventOffsetMs) {
        if (keyCode <= 0) throw new IllegalArgumentException("Key code must be positive.");
        if (action != 0 && action != 1) throw new IllegalArgumentException("Only key down/up actions are supported.");
        if (downOffsetMs < 0L || eventOffsetMs < downOffsetMs
                || eventOffsetMs > 3600000L) {
            throw new IllegalArgumentException("Macro event timing is outside the allowed range.");
        }
        this.keyCode = keyCode;
        this.action = action;
        this.downOffsetMs = downOffsetMs;
        this.eventOffsetMs = eventOffsetMs;
    }

    public String encode() {
        return keyCode + "," + action + "," + downOffsetMs + "," + eventOffsetMs;
    }

    public static MacroEvent decode(String value) {
        String[] parts = value.split(",", -1);
        if (parts.length != 4) throw new IllegalArgumentException("Invalid macro event.");
        return new MacroEvent(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]),
                Long.parseLong(parts[2]), Long.parseLong(parts[3]));
    }
}
