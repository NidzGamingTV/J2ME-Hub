package com.trg.j2mehub.runtime;

import android.os.Build;

/** Explains the Android API floor for in-Hub embedded J2ME sessions. */
public final class CompatibilityAdvisor {
    private CompatibilityAdvisor() {}

    public static boolean supportsEmbeddedSessions(int apiLevel) {
        return apiLevel >= 30;
    }

    public static String message(int apiLevel) {
        if (apiLevel < 30) {
            return "This Android version can use the profile library and Vault, but embedded multi-session game hosting requires Android 11 (API 30) or newer.";
        }
        return "Embedded sessions are supported on this Android version. Practical simultaneous capacity still depends on RAM, thermal state, and the games being used.";
    }

    public static String currentMessage() {
        return message(Build.VERSION.SDK_INT);
    }
}
