package com.trg.j2mehub.data;

import android.content.Context;

import java.io.File;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Reports vault usage and removes only JAR files not referenced by any saved profile. */
public final class VaultStorageManager {
    private static final String VAULT_DIRECTORY = "game-vault";
    private VaultStorageManager() {}

    public static long getVaultBytes(Context context) {
        return directoryBytes(new File(context.getFilesDir(), VAULT_DIRECTORY));
    }

    public static long getSessionBytes(Context context) {
        return directoryBytes(new File(context.getFilesDir(), "sessions"));
    }

    public static long cleanupUnusedJars(Context context, List<AccountProfile> profiles) {
        File vault = new File(context.getFilesDir(), VAULT_DIRECTORY);
        File[] files = vault.listFiles((dir, name) -> name.toLowerCase(java.util.Locale.ROOT)
                .endsWith(".jar"));
        if (files == null) return 0L;

        Set<String> referenced = new HashSet<>();
        if (profiles != null) {
            for (AccountProfile profile : profiles) {
                if (profile.jarAssetSha256 != null && !profile.jarAssetSha256.trim().isEmpty()) {
                    referenced.add(profile.jarAssetSha256.toLowerCase(java.util.Locale.ROOT) + ".jar");
                }
            }
        }

        long freed = 0L;
        for (File file : files) {
            if (!referenced.contains(file.getName().toLowerCase(java.util.Locale.ROOT))
                    && file.isFile()) {
                long length = file.length();
                if (file.delete()) freed += length;
            }
        }

        File[] temporary = vault.listFiles((dir, name) -> name.endsWith(".part"));
        if (temporary != null) {
            long expiredBefore = System.currentTimeMillis() - 24L * 60L * 60L * 1000L;
            for (File file : temporary) {
                if (file.isFile() && file.lastModified() < expiredBefore) {
                    long length = file.length();
                    if (file.delete()) freed += length;
                }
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
