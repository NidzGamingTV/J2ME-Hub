package com.trg.j2mehub.runtime;

import android.content.Context;
import android.content.SharedPreferences;

/** Lightweight per-profile session health and recovery counters. */
public final class SessionHealthStore {
    private static final String PREFS = "session_health_v1";
    private final SharedPreferences preferences;

    public SessionHealthStore(Context context) {
        if (context == null) throw new IllegalArgumentException("Context is required.");
        preferences = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void markStarted(long profileId) {
        if (profileId <= 0L) return;
        preferences.edit().putLong(key(profileId, "last_start"), System.currentTimeMillis()).apply();
    }

    public void markReady(long profileId) {
        if (profileId <= 0L) return;
        preferences.edit().putLong(key(profileId, "last_ready"), System.currentTimeMillis())
                .putBoolean(key(profileId, "ever_started"), true).apply();
    }

    public long getLastStart(long profileId) {
        return profileId > 0L ? preferences.getLong(key(profileId, "last_start"), 0L) : 0L;
    }

    public void markCleanExit(long profileId) {
        if (profileId <= 0L) return;
        preferences.edit().putLong(key(profileId, "last_clean_exit"), System.currentTimeMillis()).apply();
    }

    public void markCrash(long profileId) {
        if (profileId <= 0L) return;
        String countKey = key(profileId, "crashes");
        preferences.edit().putInt(countKey, SessionHealthCounters.increment(preferences.getInt(countKey, 0)))
                .putLong(key(profileId, "last_crash"), System.currentTimeMillis()).apply();
    }

    public void markRecovered(long profileId) {
        if (profileId <= 0L) return;
        String countKey = key(profileId, "recoveries");
        preferences.edit().putInt(countKey, preferences.getInt(countKey, 0) + 1)
                .putLong(key(profileId, "last_recovery"), System.currentTimeMillis()).apply();
    }

    public boolean needsRecoveryAcknowledgement(long profileId) {
        return profileId > 0L && SessionHealthCounters.needsRecovery(
                getCrashCount(profileId), getRecoveryCount(profileId));
    }

    public int getCrashCount(long profileId) {
        return profileId > 0L ? preferences.getInt(key(profileId, "crashes"), 0) : 0;
    }

    public int getRecoveryCount(long profileId) {
        return profileId > 0L ? preferences.getInt(key(profileId, "recoveries"), 0) : 0;
    }

    public long getLastStart(long profileId) {
        return profileId > 0L ? preferences.getLong(key(profileId, "last_start"), 0L) : 0L;
    }

    public boolean wasEverStarted(long profileId) {
        return profileId > 0L && preferences.getBoolean(key(profileId, "ever_started"), false);
    }

    public void clear(long profileId) {
        if (profileId <= 0L) return;
        for (String suffix : new String[]{"last_start", "last_ready", "last_clean_exit",
                "crashes", "last_crash", "recoveries", "last_recovery", "ever_started"}) {
            preferences.edit().remove(key(profileId, suffix)).apply();
        }
    }

    private static String key(long profileId, String suffix) {
        return "profile_" + profileId + "_" + suffix;
    }
}
