package com.trg.j2mehub.data;

import android.content.Context;

import java.io.File;
import java.util.List;

/** Reports storage use and removes only stale partial imports, never valid Vault games. */
public final class VaultStorageManager {
    private static final String VAULT_DIRECTORY = "game-vault";
    private static final long TEMP_FILE_MAX_AGE_MS = 24L * 60L * 60L * 1000L;

    private VaultStorageManager() {}

    public static long getVaultBytes(Context context) {
        return directoryBytes(new File(context.getFilesDir(), VAULT_DIRECTORY));
    }

    public static long getSessionBytes(Context context) {
        return directoryBytes(new File(context.getFilesDir(), "sessions"));
    }

    /**
     * Kept under its old name for API compatibility. Valid source JARs remain
     * first-class Game Vault entries even when no profile currently uses them.
     */
    public static long cleanupUnusedJars(Context context, List<AccountProfile> profiles) {
        File vault = new File(context.getFilesDir(), VAULT_DIRECTORY);
        if (!vault.isDirectory()) return 0L;
        long expiredBefore = System.currentTimeMillis() - TEMP_FILE_MAX_AGE_MS;
        long freed = cleanupPartialFiles(vault, expiredBefore);
        File metadata = new File(vault, ".metadata");
        if (metadata.isDirectory()) freed += cleanupPartialFiles(metadata, expiredBefore);
        File prepared = new File(vault, ".prepared");
        if (prepared.isDirectory()) freed += cleanupPartialFiles(prepared, expiredBefore);
        return freed;
    }

    private static long cleanupPartialFiles(File directory, long expiredBefore) {
        File[] files = directory.listFiles();
        if (files == null) return 0L;
        long freed = 0L;
        for (File file : files) {
            if (file.isDirectory()) {
                freed += cleanupPartialFiles(file, expiredBefore);
                continue;
            }
            String name = file.getName().toLowerCase(java.util.Locale.ROOT);
            boolean temporary = name.endsWith(".part") || name.endsWith(".tmp")
                    || name.startsWith("import-");
            if (temporary && file.lastModified() < expiredBefore) {
                long length = file.length();
                if (file.delete()) freed += length;
            }
        }
        return freed;
    }

    public static long directoryBytes(File directory) {
        if (directory == null || !directory.exists()) return 0L;
        if (directory.isFile()) return directory.length();
        File[] children = directory.listFiles();
        if (children == null) return 0L;
        long total = 0L;
        for (File child : children) {
            long value = directoryBytes(child);
            if (Long.MAX_VALUE - total < value) return Long.MAX_VALUE;
            total += value;
        }
        return total;
    }
}
