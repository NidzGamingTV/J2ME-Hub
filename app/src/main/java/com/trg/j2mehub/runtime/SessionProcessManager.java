package com.trg.j2mehub.runtime;

import android.app.ActivityManager;
import android.content.Context;
import android.content.SharedPreferences;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Reserves one process lane per account profile. Assignments are persisted so
 * the Hub can recover its lane map after Activity recreation. Stale reservations
 * are reconciled against the actual Android process list.
 */
public final class SessionProcessManager {
    public static final String EXTRA_PROFILE_ID = "com.trg.j2mehub.PROFILE_ID";
    public static final String EXTRA_PROFILE_NAME = "com.trg.j2mehub.PROFILE_NAME";
    public static final String EXTRA_SESSION_ROOT = "com.trg.j2mehub.SESSION_ROOT";
    public static final String EXTRA_KEEP_ALIVE = "com.trg.j2mehub.KEEP_ALIVE";
    public static final String EXTRA_LANE = "com.trg.j2mehub.LANE";
    public static final String EXTRA_SESSION_GENERATION = "com.trg.j2mehub.SESSION_GENERATION";
    public static final String ACTION_SESSION_EXITED = "com.trg.j2mehub.SESSION_EXITED";

    private static final String PREFS = "session_process_registry_v1";
    private static final long PENDING_START_GRACE_MS = 120_000L;

    private final Context appContext;
    private final SharedPreferences preferences;
    private final ActivityManager activityManager;
    private final SessionHealthStore healthStore;
    private final SessionRecoveryStore recoveryStore;

    public SessionProcessManager(Context context) {
        appContext = context.getApplicationContext();
        preferences = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        activityManager = (ActivityManager) appContext.getSystemService(Context.ACTIVITY_SERVICE);
        healthStore = new SessionHealthStore(appContext);
        recoveryStore = new SessionRecoveryStore(appContext);
        reconcile();
    }

    public synchronized SessionLanePool.Lane acquire(long profileId) {
        if (profileId <= 0L) {
            throw new IllegalArgumentException("Profile ID must be positive.");
        }
        reconcile();

        for (SessionLanePool.Lane lane : SessionLanePool.Lane.values()) {
            if (getProfile(lane) == profileId) return lane;
        }
        for (SessionLanePool.Lane lane : SessionLanePool.Lane.values()) {
            if (getProfile(lane) == 0L) {
                long previousGeneration = preferences.getLong(generationKey(lane), 0L);
                long generation = previousGeneration == Long.MAX_VALUE ? 1L : previousGeneration + 1L;
                preferences.edit()
                        .putLong(profileKey(lane), profileId)
                        .putLong(timeKey(lane), System.currentTimeMillis())
                        .putLong(generationKey(lane), generation)
                        .apply();
                return lane;
            }
        }
        throw new IllegalStateException("No unassigned isolated J2ME worker process is available.");
    }

    /**
     * Looks up the persisted worker-lane reservation without scanning
     * Android's process list. Callers must use their own recovery/attachment
     * state to decide whether to reuse or reconcile this lane. Call findLane()
     * when immediate process-death reconciliation is required.
     */
    public synchronized SessionLanePool.Lane findAssignedLane(long profileId) {
        if (profileId <= 0L) return null;
        for (SessionLanePool.Lane lane : SessionLanePool.Lane.values()) {
            if (getProfile(lane) == profileId) return lane;
        }
        return null;
    }

    public synchronized SessionLanePool.Lane findLane(long profileId) {
        reconcile();
        for (SessionLanePool.Lane lane : SessionLanePool.Lane.values()) {
            if (getProfile(lane) == profileId) return lane;
        }
        return null;
    }

    /**
     * Takes one Android process snapshot for the whole account list. This avoids
     * rescanning ActivityManager once per profile card while still reconciling
     * workers that Android has killed.
     */
    public synchronized Set<Long> getLiveProfileIds() {
        Set<String> runningProcessNames = getRunningProcessNames();
        reconcile(runningProcessNames);
        Set<Long> liveProfiles = new HashSet<>();
        for (SessionLanePool.Lane lane : SessionLanePool.Lane.values()) {
            long profileId = getProfile(lane);
            if (profileId <= 0L) continue;
            String expectedProcessName = appContext.getPackageName() + lane.getProcessSuffix();
            if (runningProcessNames.contains(expectedProcessName)) liveProfiles.add(profileId);
        }
        return Collections.unmodifiableSet(liveProfiles);
    }

    public synchronized long getGeneration(SessionLanePool.Lane lane, long profileId) {
        if (lane == null || profileId <= 0L || getProfile(lane) != profileId) return 0L;
        return preferences.getLong(generationKey(lane), 0L);
    }

    public synchronized void release(SessionLanePool.Lane lane, long profileId) {
        if (lane == null || profileId <= 0L || getProfile(lane) != profileId) return;
        clearLane(lane);
    }

    public synchronized int getReservedSessionCount() {
        reconcile();
        int count = 0;
        for (SessionLanePool.Lane lane : SessionLanePool.Lane.values()) {
            if (getProfile(lane) > 0L) count++;
        }
        return count;
    }

    public synchronized int getAvailableSessionSlots() {
        return Math.max(0, SessionLanePool.Lane.values().length - getReservedSessionCount());
    }

    public synchronized long getAssignedDurationMillis(SessionLanePool.Lane lane,
                                                        long profileId) {
        if (lane == null || profileId <= 0L || getProfile(lane) != profileId) return 0L;
        long assignedAt = preferences.getLong(timeKey(lane), 0L);
        return assignedAt <= 0L ? 0L : Math.max(0L, System.currentTimeMillis() - assignedAt);
    }

    public synchronized void reconcile() {
        reconcile(getRunningProcessNames());
    }

    private void reconcile(Set<String> runningProcessNames) {
        long now = System.currentTimeMillis();
        for (SessionLanePool.Lane lane : SessionLanePool.Lane.values()) {
            long profileId = getProfile(lane);
            String expectedProcessName = appContext.getPackageName() + lane.getProcessSuffix();
            if (profileId == 0L || runningProcessNames.contains(expectedProcessName)) continue;

            long assignedAt = preferences.getLong(timeKey(lane), 0L);
            long lastStart = healthStore.getLastStart(profileId);
            long pendingSince = Math.max(assignedAt, lastStart);
            if (pendingSince == 0L || now - pendingSince > PENDING_START_GRACE_MS) {
                if (recoveryStore.shouldRecover(profileId) && healthStore.wasEverStarted(profileId)) {
                    healthStore.markCrash(profileId);
                }
                clearLane(lane);
            }
        }
    }

    public static void releaseFromExitBroadcast(
            Context context, String laneName, long profileId, long generation) {
        if (context == null || profileId <= 0L) return;
        final SessionLanePool.Lane lane;
        try {
            lane = SessionLanePool.Lane.valueOf(laneName);
        } catch (Exception error) {
            return;
        }
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String key = profileKey(lane);
        long currentProfileId = prefs.getLong(key, 0L);
        long currentGeneration = prefs.getLong(generationKey(lane), 0L);
        // Reconciliation may already have cleared the now-dead worker's lane.
        // The persisted generation is retained as a tombstone, so a delayed
        // clean-exit event can still stop recovery unless a newer worker owns it.
        boolean reassignedElsewhere = false;
        for (SessionLanePool.Lane candidate : SessionLanePool.Lane.values()) {
            if (candidate != lane && prefs.getLong(profileKey(candidate), 0L) == profileId) {
                reassignedElsewhere = true;
                break;
            }
        }
        boolean sameLease = currentGeneration > 0L && currentGeneration == generation
                && (currentProfileId == profileId
                || (currentProfileId == 0L && !reassignedElsewhere));
        if (sameLease) {
            if (currentProfileId == profileId) {
                prefs.edit().remove(key).remove(timeKey(lane)).apply();
            }
            SessionRecoveryStore.markStopped(context, profileId);
            new SessionHealthStore(context).markCleanExit(profileId);
        }
    }

    public static String laneName(SessionLanePool.Lane lane) {
        return lane.name();
    }

    public synchronized boolean isProcessAlive(SessionLanePool.Lane lane) {
        if (lane == null) return false;
        return getRunningProcessNames().contains(
                appContext.getPackageName() + lane.getProcessSuffix());
    }

    private Set<String> getRunningProcessNames() {
        Set<String> names = new HashSet<>();
        if (activityManager == null) return names;
        List<ActivityManager.RunningAppProcessInfo> processes =
                activityManager.getRunningAppProcesses();
        if (processes == null) return names;
        for (ActivityManager.RunningAppProcessInfo process : processes) {
            if (process != null && process.processName != null) {
                names.add(process.processName);
            }
        }
        return names;
    }

    private long getProfile(SessionLanePool.Lane lane) {
        return preferences.getLong(profileKey(lane), 0L);
    }

    private void clearLane(SessionLanePool.Lane lane) {
        preferences.edit().remove(profileKey(lane)).remove(timeKey(lane)).apply();
    }

    private static String profileKey(SessionLanePool.Lane lane) {
        return "profile_" + lane.name();
    }

    private static String timeKey(SessionLanePool.Lane lane) {
        return "assigned_at_" + lane.name();
    }

    private static String generationKey(SessionLanePool.Lane lane) {
        return "generation_" + lane.name();
    }
}
