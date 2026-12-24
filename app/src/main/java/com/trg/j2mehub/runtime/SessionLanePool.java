package com.trg.j2mehub.runtime;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Reserves one profile per planned isolated runtime process lane.
 * This is an allocator only; it does not launch Android processes or MIDlets.
 */
public final class SessionLanePool {
    public enum Lane {
        PRIMARY,
        SECONDARY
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
        throw new IllegalStateException("Both isolated runtime lanes are reserved.");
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

    public synchronized Map<Lane, Long> snapshot() {
        return Collections.unmodifiableMap(new EnumMap<>(assignments));
    }
}
