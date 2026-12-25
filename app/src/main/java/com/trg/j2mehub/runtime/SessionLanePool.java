package com.trg.j2mehub.runtime;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Reserves one profile per isolated Android worker process.
 * Saved profile count is independent from the configured concurrent worker pool.
 */
public final class SessionLanePool {
    public enum Lane {
        PRIMARY(":hub_session_one", "javax.microedition.shell.SessionOneActivity"),
        SECONDARY(":hub_session_two", "javax.microedition.shell.SessionTwoActivity"),
        TERTIARY(":hub_session_three", "javax.microedition.shell.SessionThreeActivity"),
        QUATERNARY(":hub_session_four", "javax.microedition.shell.SessionFourActivity"),
        QUINARY(":hub_session_five", "javax.microedition.shell.SessionFiveActivity"),
        SENARY(":hub_session_six", "javax.microedition.shell.SessionSixActivity"),
        WORKER_07(":hub_session_07", "javax.microedition.shell.Session07Activity"),
        WORKER_08(":hub_session_08", "javax.microedition.shell.Session08Activity"),
        WORKER_09(":hub_session_09", "javax.microedition.shell.Session09Activity"),
        WORKER_10(":hub_session_10", "javax.microedition.shell.Session10Activity"),
        WORKER_11(":hub_session_11", "javax.microedition.shell.Session11Activity"),
        WORKER_12(":hub_session_12", "javax.microedition.shell.Session12Activity"),
        WORKER_13(":hub_session_13", "javax.microedition.shell.Session13Activity"),
        WORKER_14(":hub_session_14", "javax.microedition.shell.Session14Activity"),
        WORKER_15(":hub_session_15", "javax.microedition.shell.Session15Activity"),
        WORKER_16(":hub_session_16", "javax.microedition.shell.Session16Activity"),
        WORKER_17(":hub_session_17", "javax.microedition.shell.Session17Activity"),
        WORKER_18(":hub_session_18", "javax.microedition.shell.Session18Activity"),
        WORKER_19(":hub_session_19", "javax.microedition.shell.Session19Activity"),
        WORKER_20(":hub_session_20", "javax.microedition.shell.Session20Activity"),
        WORKER_21(":hub_session_21", "javax.microedition.shell.Session21Activity"),
        WORKER_22(":hub_session_22", "javax.microedition.shell.Session22Activity"),
        WORKER_23(":hub_session_23", "javax.microedition.shell.Session23Activity"),
        WORKER_24(":hub_session_24", "javax.microedition.shell.Session24Activity"),
        WORKER_25(":hub_session_25", "javax.microedition.shell.Session25Activity"),
        WORKER_26(":hub_session_26", "javax.microedition.shell.Session26Activity"),
        WORKER_27(":hub_session_27", "javax.microedition.shell.Session27Activity"),
        WORKER_28(":hub_session_28", "javax.microedition.shell.Session28Activity"),
        WORKER_29(":hub_session_29", "javax.microedition.shell.Session29Activity"),
        WORKER_30(":hub_session_30", "javax.microedition.shell.Session30Activity"),
        WORKER_31(":hub_session_31", "javax.microedition.shell.Session31Activity"),
        WORKER_32(":hub_session_32", "javax.microedition.shell.Session32Activity");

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
        throw new IllegalStateException("No unassigned isolated worker process is available.");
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
