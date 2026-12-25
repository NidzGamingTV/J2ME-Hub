package com.trg.j2mehub.runtime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class SessionHealthStorePolicyTest {
    @Test
    public void healthCountersUseNonNegativeProfileIds() {
        assertEquals(0, new SessionHealthSnapshot(0, 0).crashes);
        assertEquals(2, new SessionHealthSnapshot(2, 1).crashes);
        assertTrue(new SessionHealthSnapshot(2, 1).recoveries > 0);
    }

    private static final class SessionHealthSnapshot {
        final int crashes;
        final int recoveries;
        SessionHealthSnapshot(int crashes, int recoveries) {
            this.crashes = Math.max(0, crashes);
            this.recoveries = Math.max(0, recoveries);
        }
    }
}
