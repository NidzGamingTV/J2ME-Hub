package com.trg.j2mehub.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class ProfileSettingsTest {
    @Test
    public void settingsRoundTripWithoutLosingPerGameValues() {
        ProfileSettings original = new ProfileSettings(30, 0.75f, false, true, 55, "LANDSCAPE", "29=62,22=66");
        ProfileSettings restored = ProfileSettings.decode(original.encode());

        assertEquals(30, restored.targetFps);
        assertEquals(0.75f, restored.renderScale, 0.001f);
        assertFalse(restored.soundEnabled);
        assertTrue(restored.keepScreenOn);
        assertEquals(55, restored.buttonOpacity);
        assertEquals("LANDSCAPE", restored.orientation);
        assertEquals("29=62,22=66", restored.keymap);
    }

    @Test
    public void settingsClampUnsafeValuesAndRejectUnknownOrientation() {
        ProfileSettings settings = new ProfileSettings(99, 3.0f, true, false, -10, "SIDEWAYS");
        assertEquals(60, settings.targetFps);
        assertEquals(1.0f, settings.renderScale, 0.001f);
        assertEquals(10, settings.buttonOpacity);
        assertEquals("AUTO", settings.orientation);
    }

    @Test
    public void invalidKeymapStringIsDiscarded() {
        ProfileSettings settings = new ProfileSettings(20, 0.85f, true, false,
                75, "AUTO", "29=62;../../bad");
        assertEquals("", settings.keymap);
    }

    @Test
    public void corruptedStoredSettingsReturnSafeDefaults() {
        ProfileSettings settings = ProfileSettings.decode("broken");
        assertEquals(ProfileSettings.defaults().targetFps, settings.targetFps);
        assertEquals(ProfileSettings.defaults().renderScale, settings.renderScale, 0.001f);
    }
}
