package com.trg.j2mehub.runtime;

import android.content.Context;
import android.content.SharedPreferences;

/** Small persistent pause-state registry for independent live sessions. */
public final class SessionControlStore {
    private static final String PREFS = "session_control_state_v1";
    private final SharedPreferences preferences;

    public SessionControlStore(Context context) {
        if (context == null) throw new IllegalArgumentException("Context is required.");
        preferences = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void setPaused(long profileId, boolean paused) {
        if (profileId <= 0L) return;
        preferences.edit().putBoolean(key(profileId), paused).apply();
    }

    public boolean isPaused(long profileId) {
        return profileId > 0L && preferences.getBoolean(key(profileId), false);
    }

    public void clear(long profileId) {
        if (profileId > 0L) preferences.edit().remove(key(profileId)).apply();
    }

    private static String key(long profileId) {
        return "paused_" + profileId;
    }
}
