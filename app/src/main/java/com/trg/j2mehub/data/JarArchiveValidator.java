package com.trg.j2mehub.data;

import java.io.File;
import java.io.IOException;
import java.util.Enumeration;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/** Checks the JAR container before it is attached to an account profile. */
public final class JarArchiveValidator {
    private JarArchiveValidator() { }

    public static void validate(File file) throws IOException {
        if (file == null || !file.isFile() || file.length() == 0L) {
            throw new IOException("The selected file is empty or unavailable.");
        }
        try (JarFile jar = new JarFile(file, false)) {
            Enumeration<JarEntry> entries = jar.entries();
            if (!entries.hasMoreElements()) {
                throw new IOException("The selected JAR archive contains no entries.");
            }
        } catch (IOException error) {
            throw new IOException("The selected file is not a valid JAR archive: " +
                    error.getMessage(), error);
        }
    }
}
