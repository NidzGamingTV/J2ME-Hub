package com.trg.j2mehub.runtime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertThrows;

import java.io.File;
import java.io.IOException;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public final class SessionStorageLayoutTest {
    @Rule
    public final TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void profileRootsAreDistinctAndShareOnlyTheSessionsParent() throws Exception {
        File appFiles = temporaryFolder.newFolder("app-files");

        File first = SessionStorageLayout.profileRoot(appFiles, 101L);
        File second = SessionStorageLayout.profileRoot(appFiles, 202L);

        assertNotEquals(first.getCanonicalPath(), second.getCanonicalPath());
        assertEquals(new File(appFiles, "sessions").getCanonicalPath(),
                first.getParentFile().getCanonicalPath());
        assertEquals(first.getParentFile().getCanonicalPath(),
                second.getParentFile().getCanonicalPath());
    }

    @Test
    public void ensureProfileRootCreatesIsolatedDirectory() throws Exception {
        File appFiles = temporaryFolder.newFolder("app-files");

        File root = SessionStorageLayout.ensureProfileRoot(appFiles, 101L);

        assertTrue(root.isDirectory());
        assertEquals("profile_101", root.getName());
    }

    @Test
    public void rejectsInvalidProfileIds() throws Exception {
        File appFiles = temporaryFolder.newFolder("app-files");

        assertThrows(IllegalArgumentException.class,
                () -> SessionStorageLayout.profileRoot(appFiles, 0L));
        assertThrows(IllegalArgumentException.class,
                () -> SessionStorageLayout.profileRoot(appFiles, -1L));
    }

    @Test
    public void rejectsMissingApplicationFilesDirectory() {
        assertThrows(IllegalArgumentException.class,
                () -> SessionStorageLayout.profileRoot(null, 101L));
    }
}
