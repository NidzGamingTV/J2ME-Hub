package com.trg.j2mehub.runtime;

/**
 * Keeps the profile's configured rendering rate when a worker is backgrounded.
 * The background worker releases its remote display surface instead of slowing
 * the Canvas flush thread, which may also be used by a game's update loop.
 */
public final class SessionRenderPolicy {
    public static final int DEFAULT_TARGET_FPS = 30;

    private SessionRenderPolicy() { }

    public static int effectiveTargetFps(int configuredFps, boolean foreground) {
        return configuredFps <= 0 ? DEFAULT_TARGET_FPS : configuredFps;
    }

    public static String stateKey(long generation, String settingsJson, boolean foreground) {
        String settings = settingsJson == null ? "" : settingsJson;
        return generation + "|" + (foreground ? "foreground" : "background") + "|" + settings;
    }

    public static boolean shouldDispatch(String lastStateKey, String nextStateKey) {
        return nextStateKey != null && !nextStateKey.equals(lastStateKey);
    }
}
