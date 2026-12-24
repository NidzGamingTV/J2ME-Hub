package com.trg.j2mehub.runtime;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class SessionLeaseTokenTest {
    @Test
    public void matchesTheCurrentProfileAndWorkerGeneration() {
        assertTrue(SessionLeaseToken.matches(101L, 101L, 7L, 7L));
    }

    @Test
    public void rejectsDelayedExitFromAnOlderGenerationOfTheSameProfile() {
        assertFalse(SessionLeaseToken.matches(101L, 101L, 8L, 7L));
    }

    @Test
    public void rejectsExitFromAnotherProfileOrAnInvalidGeneration() {
        assertFalse(SessionLeaseToken.matches(202L, 101L, 7L, 7L));
        assertFalse(SessionLeaseToken.matches(101L, 101L, 0L, 0L));
    }
}
