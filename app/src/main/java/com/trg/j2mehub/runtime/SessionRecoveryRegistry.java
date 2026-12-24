package com.trg.j2mehub.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;

/** Ordered set of profile IDs that should be live again when the Hub recovers. */
public final class SessionRecoveryRegistry {
    private final LinkedHashSet<Long> profiles = new LinkedHashSet<>();

    public synchronized void markRunning(long profileId) {
        requireProfileId(profileId);
        profiles.add(profileId);
    }

    public synchronized void markStopped(long profileId) {
        if (profileId > 0L) profiles.remove(profileId);
    }

    public synchronized boolean shouldRecover(long profileId) {
        return profiles.contains(profileId);
    }

    public synchronized List<Long> snapshot() {
        return Collections.unmodifiableList(new ArrayList<>(profiles));
    }

    public synchronized String encode() {
        StringBuilder output = new StringBuilder();
        for (Long profileId : profiles) {
            if (output.length() > 0) output.append(',');
            output.append(profileId);
        }
        return output.toString();
    }

    public synchronized void restore(String encoded) {
        profiles.clear();
        if (encoded == null || encoded.trim().isEmpty()) return;
        for (String part : encoded.split(",")) {
            try {
                long profileId = Long.parseLong(part.trim());
                if (profileId > 0L) profiles.add(profileId);
            } catch (NumberFormatException ignored) {
                // Ignore corrupt entries; valid profile IDs remain recoverable.
            }
        }
    }

    private static void requireProfileId(long profileId) {
        if (profileId <= 0L) {
            throw new IllegalArgumentException("Profile ID must be positive.");
        }
    }
}
