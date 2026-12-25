package com.trg.j2mehub.runtime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class SessionHealthCountersTest {
    @Test
    public void incrementsCountersWithoutOverflow() {
        assertEquals(1, SessionHealthCounters.increment(0));
        assertEquals(Integer.MAX_VALUE, SessionHealthCounters.increment(Integer.MAX_VALUE));
        assertEquals(1, SessionHealthCounters.increment(-10));
    }

    @Test
    public void recoveryIsPendingUntilCrashCountIsAcknowledged() {
        assertTrue(SessionHealthCounters.needsRecovery(2, 1));
        assertFalse(SessionHealthCounters.needsRecovery(2, 2));
        assertFalse(SessionHealthCounters.needsRecovery(-1, -2));
    }
}
