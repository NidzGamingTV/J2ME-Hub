package com.trg.j2mehub.runtime;

/** Pure helpers for saturating crash/recovery counters and recovery acknowledgement. */
public final class SessionHealthCounters {
    private SessionHealthCounters() {}

    public static int increment(int value) {
        return value >= Integer.MAX_VALUE ? Integer.MAX_VALUE : Math.max(0, value) + 1;
    }

    public static boolean needsRecovery(int crashes, int recoveries) {
        return Math.max(0, recoveries) < Math.max(0, crashes);
    }
}
