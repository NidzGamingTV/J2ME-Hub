package com.trg.j2mehub.data;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class ProfileBackupManagerTest {
    @Test
    public void acceptsOnlyKnownProfileBackupEntries() {
        assertTrue(ProfileBackupManager.isSafeEntryName("profile.properties"));
        assertTrue(ProfileBackupManager.isSafeEntryName("game.jar"));
        assertTrue(ProfileBackupManager.isSafeEntryName("macros.properties"));
        assertTrue(ProfileBackupManager.isSafeEntryName("session/data/recordstore.bin"));
        assertTrue(ProfileBackupManager.isSafeEntryName("session/config/config.json"));
    }

    @Test
    public void rejectsTraversalAbsoluteAndUnknownEntries() {
        assertFalse(ProfileBackupManager.isSafeEntryName("../outside.txt"));
        assertFalse(ProfileBackupManager.isSafeEntryName("session/../../outside.txt"));
        assertFalse(ProfileBackupManager.isSafeEntryName("/absolute.txt"));
        assertFalse(ProfileBackupManager.isSafeEntryName("profile.properties/extra"));
        assertFalse(ProfileBackupManager.isSafeEntryName("other.bin"));
        assertFalse(ProfileBackupManager.isSafeEntryName("macros.properties/evil"));
        assertFalse(ProfileBackupManager.isSafeEntryName(null));
    }
}
