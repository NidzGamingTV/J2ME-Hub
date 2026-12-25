package com.trg.j2mehub.data;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Imports JAR files into app-private immutable storage. Identical archives are
 * deduplicated by SHA-256; profile records reference the resulting vault path.
 */
public final class GameVault {
    private static final String DIRECTORY_NAME = "game-vault";
    private static final long MAX_ARCHIVE_BYTES = 256L * 1024L * 1024L;
    private final Context appContext;

    public GameVault(Context context) {
        appContext = context.getApplicationContext();
    }

    /** Imports a local archive through the same validation and deduplication path as SAF. */
    public GameAsset importJarFile(File file) throws IOException {
        if (file == null || !file.isFile()) {
            throw new IOException("The backup does not contain a readable game JAR.");
        }
        return importJar(Uri.fromFile(file));
    }

    public GameAsset importJar(Uri uri) throws IOException {
        if (uri == null) {
            throw new IOException("No JAR file was selected.");
        }

        ContentResolver resolver = appContext.getContentResolver();
        String displayName = resolveDisplayName(resolver, uri);
        if (!displayName.toLowerCase(java.util.Locale.ROOT).endsWith(".jar")) {
            throw new IOException("Please select a .jar file.");
        }

        File vaultDir = new File(appContext.getFilesDir(), DIRECTORY_NAME);
        if (!vaultDir.isDirectory() && !vaultDir.mkdirs()) {
            throw new IOException("Unable to create the private Game Vault directory.");
        }

        MessageDigest digest = sha256Digest();
        File temp = File.createTempFile("import-", ".part", vaultDir);
        long totalBytes = 0L;
        boolean moved = false;
        try {
            InputStream raw = resolver.openInputStream(uri);
            if (raw == null) {
                throw new IOException("The selected file provider returned no data.");
            }
            try (InputStream input = new BufferedInputStream(raw);
                 BufferedOutputStream output =
                         new BufferedOutputStream(new FileOutputStream(temp))) {
                byte[] buffer = new byte[32 * 1024];
                int read;
                while ((read = input.read(buffer)) != -1) {
                    totalBytes += read;
                    if (totalBytes > MAX_ARCHIVE_BYTES) {
                        throw new IOException("JAR exceeds the 256 MB import limit.");
                    }
                    digest.update(buffer, 0, read);
                    output.write(buffer, 0, read);
                }
                output.flush();
            }

            JarArchiveValidator.validate(temp);
            String hash = toHex(digest.digest());
            File destination = new File(vaultDir, hash + ".jar");

            if (destination.isFile() && destination.length() == totalBytes) {
                // An identical file is already stored; retain one immutable copy.
                if (!temp.delete()) temp.deleteOnExit();
            } else {
                if (destination.exists() && !destination.delete()) {
                    throw new IOException("Unable to replace an incomplete vault entry.");
                }
                if (!temp.renameTo(destination)) {
                    throw new IOException("Unable to finalize the private JAR copy.");
                }
                moved = true;
            }
            return new GameAsset(hash, destination.getAbsolutePath(),
                    displayName, totalBytes);
        } finally {
            if (!moved && temp.exists() && !temp.delete()) {
                temp.deleteOnExit();
            }
        }
    }

    private static String resolveDisplayName(ContentResolver resolver, Uri uri) {
        try (Cursor cursor = resolver.query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) {
                    String name = cursor.getString(index);
                    if (name != null && !name.trim().isEmpty()) return name.trim();
                }
            }
        } catch (RuntimeException ignored) {
            // Some document providers do not expose OpenableColumns.
        }
        String fallback = uri.getLastPathSegment();
        return fallback == null || fallback.trim().isEmpty() ? "game.jar" : fallback;
    }

    private static MessageDigest sha256Digest() throws IOException {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException error) {
            throw new IOException("SHA-256 is unavailable on this device.", error);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder output = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            output.append(String.format(java.util.Locale.ROOT, "%02x", value & 0xff));
        }
        return output.toString();
    }
}
