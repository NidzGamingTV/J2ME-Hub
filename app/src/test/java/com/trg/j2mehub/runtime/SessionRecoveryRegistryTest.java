package com.trg.j2mehub.runtime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Test;

public final class SessionRecoveryRegistryTest {
    @Test
    public void preservesRecoveryOrderAndIgnoresDuplicateStartRequests() {
        SessionRecoveryRegistry registry = new SessionRecoveryRegistry();
        registry.markRunning(101L);
        registry.markRunning(202L);
        registry.markRunning(101L);

        assertEquals(Arrays.asList(101L, 202L), registry.snapshot());
        assertEquals("101,202", registry.encode());
    }

    @Test
    public void stoppedSessionIsRemovedWithoutAffectingOtherProfiles() {
        SessionRecoveryRegistry registry = new SessionRecoveryRegistry();
        registry.markRunning(101L);
        registry.markRunning(202L);
        registry.markStopped(101L);

        assertFalse(registry.shouldRecover(101L));
        assertTrue(registry.shouldRecover(202L));
        assertEquals(Collections.singletonList(202L), registry.snapshot());
    }

    @Test
    public void restoresValidEntriesAndSkipsCorruptOrInvalidValues() {
        SessionRecoveryRegistry registry = new SessionRecoveryRegistry();
        registry.restore("101, bad, 0, -5,202,101");

        assertEquals(Arrays.asList(101L, 202L), registry.snapshot());
        assertEquals("101,202", registry.encode());
    }

    @Test
    public void emptySnapshotAndNullRestoreAreSafe() {
        SessionRecoveryRegistry registry = new SessionRecoveryRegistry();
        registry.restore(null);

        assertTrue(registry.snapshot().isEmpty());
        assertEquals("", registry.encode());
    }
}
