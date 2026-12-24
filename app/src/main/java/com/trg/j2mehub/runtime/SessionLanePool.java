package com.trg.j2mehub.runtime;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Reserves one profile per isolated worker-process slot.
 * Slots are allocated dynamically and independently from saved-account count.
 */
public final class SessionLanePool {
    public enum Lane {
        PRIMARY(":hub_session_one", "javax.microedition.shell.SessionOneActivity"),
        SECONDARY(":hub_session_two", "javax.microedition.shell.SessionTwoActivity"),
        TERTIARY(":hub_session_three", "javax.microedition.shell.SessionThreeActivity"),
        QUATERNARY(":hub_session_four", "javax.microedition.shell.SessionFourActivity"),
        QUINARY(":hub_session_five", "javax.microedition.shell.SessionFiveActivity"),
        SENARY(":hub_session_six", "javax.microedition.shell.SessionSixActivity");

        private final String processSuffix;
        private final String workerActivityClassName;

        Lane(String processSuffix, String workerActivityClassName) {
            this.processSuffix = processSuffix;
            this.workerActivityClassName = workerActivityClassName;
        }

        public String getProcessSuffix() {
            return processSuffix;
        }

        public String getWorkerActivityClassName() {
            return workerActivityClassName;
        }
    }

    private final EnumMap<Lane, Long> assignments = new EnumMap<>(Lane.class);

    public synchronized Lane acquire(long profileId) {
        if (profileId <= 0L) {
            throw new IllegalArgumentException("Profile ID must be positive.");
        }
        for (Map.Entry<Lane, Long> entry : assignments.entrySet()) {
            if (entry.getValue() == profileId) return entry.getKey();
        }
        for (Lane lane : Lane.values()) {
            if (!assignments.containsKey(lane)) {
                assignments.put(lane, profileId);
                return lane;
            }
        }
        throw new IllegalStateException("All six isolated runtime lanes are reserved.");
    }

    public synchronized boolean release(Lane lane, long profileId) {
        if (lane == null || profileId <= 0L) return false;
        Long assigned = assignments.get(lane);
        if (assigned == null || assigned != profileId) return false;
        assignments.remove(lane);
        return true;
    }

    public synchronized Lane findLane(long profileId) {
        for (Map.Entry<Lane, Long> entry : assignments.entrySet()) {
            if (entry.getValue() == profileId) return entry.getKey();
        }
        return null;
    }

    public synchronized int getReservedCount() {
        return assignments.size();
    }

    public int getCapacity() {
        return Lane.values().length;
    }

    public synchronized Map<Lane, Long> snapshot() {
        return Collections.unmodifiableMap(new EnumMap<>(assignments));
    }
}
