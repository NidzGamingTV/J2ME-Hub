package com.trg.j2mehub.runtime;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;

/** Persists intended live sessions independently from transient process-lane ownership. */
public final class SessionRecoveryStore {
    private static final String PREFS = "session_recovery_registry_v1";
    private static final String KEY_PROFILES = "recoverable_profiles";
    private static final Object LOCK = new Object();

    private final SharedPreferences preferences;

    public SessionRecoveryStore(Context context) {
        if (context == null) throw new IllegalArgumentException("Context is required.");
        preferences = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void markRunning(long profileId) {
        synchronized (LOCK) {
            SessionRecoveryRegistry registry = readRegistry();
            registry.markRunning(profileId);
            writeRegistry(registry);
        }
    }

    public void markStopped(long profileId) {
        synchronized (LOCK) {
            SessionRecoveryRegistry registry = readRegistry();
            registry.markStopped(profileId);
            writeRegistry(registry);
        }
    }

    public boolean shouldRecover(long profileId) {
        synchronized (LOCK) {
            return readRegistry().shouldRecover(profileId);
        }
    }

    public java.util.List<Long> getRecoverableProfiles() {
        synchronized (LOCK) {
            return readRegistry().snapshot();
        }
    }

    private SessionRecoveryRegistry readRegistry() {
        SessionRecoveryRegistry registry = new SessionRecoveryRegistry();
        registry.restore(preferences.getString(KEY_PROFILES, ""));
        return registry;
    }

    @SuppressLint("ApplySharedPref")
    private void writeRegistry(SessionRecoveryRegistry registry) {
        // This small registry is the recovery intent; flush it before a worker
        // launch/close can be followed by an abrupt process termination.
        preferences.edit().putString(KEY_PROFILES, registry.encode()).commit();
    }

    public static void markStopped(Context context, long profileId) {
        new SessionRecoveryStore(context).markStopped(profileId);
    }
}
