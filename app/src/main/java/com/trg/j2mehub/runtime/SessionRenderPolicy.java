package com.trg.j2mehub.runtime;

/**
 * Small, deterministic policy for switching a worker between visible and
 * background rendering without reconfiguring every open session on each UI refresh.
 */
public final class SessionRenderPolicy {
    public static final int DEFAULT_TARGET_FPS = 30;
    public static final int BACKGROUND_TARGET_FPS = 15;

    private SessionRenderPolicy() { }

    public static int effectiveTargetFps(int configuredFps, boolean foreground) {
        int requested = configuredFps <= 0 ? DEFAULT_TARGET_FPS : configuredFps;
        return foreground ? requested : Math.min(requested, BACKGROUND_TARGET_FPS);
    }

    public static String stateKey(long generation, String settingsJson, boolean foreground) {
        String settings = settingsJson == null ? "" : settingsJson;
        return generation + "|" + (foreground ? "foreground" : "background") + "|" + settings;
    }

    public static boolean shouldDispatch(String lastStateKey, String nextStateKey) {
        return nextStateKey != null && !nextStateKey.equals(lastStateKey);
    }
}
