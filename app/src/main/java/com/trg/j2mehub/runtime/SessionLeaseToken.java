package com.trg.j2mehub.runtime;

/** Identifies one exact worker assignment so delayed exit events cannot clear a newer lease. */
public final class SessionLeaseToken {
    private SessionLeaseToken() {}

    public static boolean matches(
            long currentProfileId,
            long reportedProfileId,
            long currentGeneration,
            long reportedGeneration
    ) {
        return currentProfileId > 0L
                && currentProfileId == reportedProfileId
                && currentGeneration > 0L
                && currentGeneration == reportedGeneration;
    }

    public static boolean shouldWaitForClosingWorker(
            long laneProfileId,
            long requestedProfileId,
            boolean workerProcessAlive,
            boolean recoveryRequested
    ) {
        return laneProfileId > 0L
                && laneProfileId == requestedProfileId
                && workerProcessAlive
                && !recoveryRequested;
    }
}
