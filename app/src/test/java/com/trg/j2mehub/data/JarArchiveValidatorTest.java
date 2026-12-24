package com.trg.j2mehub.data;

import static org.junit.Assert.assertThrows;

import org.junit.Test;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

public final class JarArchiveValidatorTest {
    @Test
    public void acceptsAReadableJarArchive() throws Exception {
        File file = File.createTempFile("j2me-hub-", ".jar");
        try {
            try (JarOutputStream jar = new JarOutputStream(new FileOutputStream(file))) {
                jar.putNextEntry(new JarEntry("META-INF/MANIFEST.MF"));
                jar.write("Manifest-Version: 1.0\nMIDlet-Name: Test\n\n"
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8));
                jar.closeEntry();
                jar.putNextEntry(new JarEntry("test.txt"));
                jar.write("fixture".getBytes(java.nio.charset.StandardCharsets.UTF_8));
                jar.closeEntry();
            }
            JarArchiveValidator.validate(file);
        } finally {
            if (file.exists()) file.delete();
        }
    }

    @Test
    public void rejectsAnInvalidArchive() throws Exception {
        File file = File.createTempFile("j2me-hub-invalid-", ".jar");
        try {
            try (FileOutputStream output = new FileOutputStream(file)) {
                output.write("not-a-jar".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
            assertThrows(IOException.class, () -> JarArchiveValidator.validate(file));
        } finally {
            if (file.exists()) file.delete();
        }
    }
}
