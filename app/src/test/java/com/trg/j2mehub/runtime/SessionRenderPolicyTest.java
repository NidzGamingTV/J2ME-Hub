package com.trg.j2mehub.runtime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class SessionRenderPolicyTest {
    @Test
    public void foregroundUsesConfiguredFpsOrDefault() {
        assertEquals(60, SessionRenderPolicy.effectiveTargetFps(60, true));
        assertEquals(30, SessionRenderPolicy.effectiveTargetFps(0, true));
        assertEquals(30, SessionRenderPolicy.effectiveTargetFps(-1, true));
    }

    @Test
    public void backgroundRenderingIsCappedWithoutPausingTheSession() {
        assertEquals(15, SessionRenderPolicy.effectiveTargetFps(60, false));
        assertEquals(15, SessionRenderPolicy.effectiveTargetFps(30, false));
        assertEquals(8, SessionRenderPolicy.effectiveTargetFps(8, false));
        assertEquals(15, SessionRenderPolicy.effectiveTargetFps(0, false));
    }

    @Test
    public void workerSettingsAreDispatchedOnlyWhenItsEffectiveStateChanges() {
        String foreground = SessionRenderPolicy.stateKey(3L, "{fps:60}", true);
        String sameForeground = SessionRenderPolicy.stateKey(3L, "{fps:60}", true);
        String background = SessionRenderPolicy.stateKey(3L, "{fps:60}", false);
        String updatedSettings = SessionRenderPolicy.stateKey(3L, "{fps:30}", false);
        String nextGeneration = SessionRenderPolicy.stateKey(4L, "{fps:30}", false);

        assertTrue(SessionRenderPolicy.shouldDispatch(null, foreground));
        assertFalse(SessionRenderPolicy.shouldDispatch(foreground, sameForeground));
        assertTrue(SessionRenderPolicy.shouldDispatch(foreground, background));
        assertTrue(SessionRenderPolicy.shouldDispatch(background, updatedSettings));
        assertTrue(SessionRenderPolicy.shouldDispatch(updatedSettings, nextGeneration));
    }

    @Test
    public void stateKeyIncludesGenerationAndForegroundMode() {
        assertFalse(SessionRenderPolicy.stateKey(1L, "settings", true).equals(
                SessionRenderPolicy.stateKey(2L, "settings", true)));
        assertFalse(SessionRenderPolicy.stateKey(1L, "settings", true).equals(
                SessionRenderPolicy.stateKey(1L, "settings", false)));
    }
}
