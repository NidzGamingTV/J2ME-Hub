package com.trg.j2mehub.runtime;

import android.content.Context;
import android.content.SharedPreferences;

/** Lightweight preferences for device-wide Hub performance policy. */
public final class PerformanceSettingsStore {
    private static final String PREFS = "hub_performance_v1";
    private static final String MODE_KEY = "mode";
    private static final String LIMIT_KEY = "manual_session_limit";
    private final SharedPreferences preferences;

    public PerformanceSettingsStore(Context context) {
        if (context == null) throw new IllegalArgumentException("Context is required.");
        preferences = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public PerformanceMode getMode() {
        try {
            return PerformanceMode.valueOf(preferences.getString(MODE_KEY, "BALANCED"));
        } catch (Exception ignored) {
            return PerformanceMode.BALANCED;
        }
    }

    public void setMode(PerformanceMode mode) {
        preferences.edit().putString(MODE_KEY,
                (mode == null ? PerformanceMode.BALANCED : mode).name()).apply();
    }

    /** Zero means automatic; positive values are capped by measured hardware limits. */
    public int getManualSessionLimit() {
        return Math.max(0, Math.min(PerformancePolicy.MAX_CONFIGURED_SESSIONS,
                preferences.getInt(LIMIT_KEY, 0)));
    }

    public void setManualSessionLimit(int limit) {
        preferences.edit().putInt(LIMIT_KEY,
                Math.max(0, Math.min(PerformancePolicy.MAX_CONFIGURED_SESSIONS, limit))).apply();
    }
}
