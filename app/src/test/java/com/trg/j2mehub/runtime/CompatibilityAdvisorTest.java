package com.trg.j2mehub.runtime;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class CompatibilityAdvisorTest {
    @Test
    public void embeddedSessionsRequireAndroidEleven() {
        assertFalse(CompatibilityAdvisor.supportsEmbeddedSessions(29));
        assertTrue(CompatibilityAdvisor.supportsEmbeddedSessions(30));
        assertTrue(CompatibilityAdvisor.supportsEmbeddedSessions(35));
    }

    @Test
    public void compatibilityMessageExplainsOlderAndroidLimit() {
        assertTrue(CompatibilityAdvisor.message(28).contains("Android 11"));
        assertTrue(CompatibilityAdvisor.message(30).contains("RAM"));
    }
}
