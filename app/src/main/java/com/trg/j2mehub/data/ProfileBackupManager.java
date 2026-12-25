package com.trg.j2mehub.data;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;

import com.trg.j2mehub.runtime.SessionStorageLayout;
import com.trg.j2mehub.runtime.MacroStore;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Properties;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/** Export and restore one profile, its private JAR, settings, and full J2ME session data. */
public final class ProfileBackupManager {
    private static final long MAX_ARCHIVE_BYTES = 1024L * 1024L * 1024L;
    private static final int MAX_ENTRIES = 10000;
    private static final int BUFFER_SIZE = 32 * 1024;

    private ProfileBackupManager() {}

    public static void exportProfile(Context context, AccountProfile profile,
                                     File sessionRoot, Uri destination) throws IOException {
        if (context == null || profile == null || destination == null) {
            throw new IllegalArgumentException("Context, profile, and destination are required.");
        }
        if (!profile.hasPrivateJarCopy() || !new File(profile.jarFilePath).isFile()) {
            throw new IOException("Attach a private JAR copy before backing up this profile.");
        }
        ContentResolver resolver = context.getContentResolver();
        OutputStream raw = resolver.openOutputStream(destination, "w");
        if (raw == null) throw new IOException("The selected destination cannot be written.");

        try (ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(raw))) {
            zip.setLevel(java.util.zip.Deflater.BEST_SPEED);
            Properties metadata = new Properties();
            metadata.setProperty("format_version", "1");
            metadata.setProperty("display_name", safeValue(profile.displayName));
            metadata.setProperty("game_title", safeValue(profile.gameTitle));
            metadata.setProperty("in_game_name", safeValue(profile.inGameName));
            metadata.setProperty("group_name", safeValue(profile.groupName));
            metadata.setProperty("settings", safeValue(profile.settingsJson));
            metadata.setProperty("jar_file_name", safeValue(profile.jarFileName));
            metadata.setProperty("jar_sha256", safeValue(profile.jarAssetSha256));
            metadata.setProperty("created_at", String.valueOf(profile.createdAt));

            zip.putNextEntry(new ZipEntry("profile.properties"));
            metadata.store(zip, "J2ME Hub profile backup");
            zip.closeEntry();

            Properties macros = new Properties();
            for (Map.Entry<String, String> entry
                    : MacroStore.exportProfile(context, profile.id).entrySet()) {
                macros.setProperty(entry.getKey(), entry.getValue());
            }
            zip.putNextEntry(new ZipEntry("macros.properties"));
            macros.store(zip, "J2ME Hub profile macros");
            zip.closeEntry();

            addFile(zip, new File(profile.jarFilePath), "game.jar");
            if (sessionRoot != null && sessionRoot.isDirectory()) {
                File canonicalRoot = sessionRoot.getCanonicalFile();
                File expectedRoot = SessionStorageLayout.profileRoot(
                        context.getFilesDir(), profile.id);
                if (!canonicalRoot.equals(expectedRoot)) {
                    throw new IOException("Refusing to export data outside this profile's session root.");
                }
                addDirectory(zip, canonicalRoot, canonicalRoot, "session/");
            }
            zip.finish();
        }
    }

    public static long restoreProfile(Context context, AccountStore store, Uri source)
            throws IOException {
        if (context == null || store == null || source == null) {
            throw new IllegalArgumentException("Context, profile store, and source are required.");
        }
        File restoreParent = new File(context.getCacheDir(), "profile-restore");
        if (!restoreParent.isDirectory() && !restoreParent.mkdirs()) {
            throw new IOException("Unable to create a temporary restore directory.");
        }
        File staging = new File(restoreParent, "restore-" + System.nanoTime());
        if (!staging.mkdirs()) throw new IOException("Unable to create a restore staging directory.");

        long newProfileId = -1L;
        try {
            extractArchive(context.getContentResolver(), source, staging);
            File metadataFile = new File(staging, "profile.properties");
            File jarFile = new File(staging, "game.jar");
            if (!metadataFile.isFile() || !jarFile.isFile()) {
                throw new IOException("The backup is missing profile metadata or game.jar.");
            }
            JarArchiveValidator.validate(jarFile);

            Properties metadata = new Properties();
            try (InputStream input = new BufferedInputStream(new FileInputStream(metadataFile))) {
                metadata.load(input);
            }
            if (!"1".equals(metadata.getProperty("format_version"))) {
                throw new IOException("Unsupported J2ME Hub backup format.");
            }

            String displayName = bounded(metadata.getProperty("display_name"), "Restored account", 120);
            String gameTitle = bounded(metadata.getProperty("game_title"), "Restored game", 120);
            String inGameName = bounded(metadata.getProperty("in_game_name"), "", 120);
            String groupName = bounded(metadata.getProperty("group_name"), "", 80);
            String settings = bounded(metadata.getProperty("settings"), "v1;20;0.85;true;false;75,AUTO", 500);

            GameAsset asset = new GameVault(context).importJarFile(jarFile);
            String expectedHash = metadata.getProperty("jar_sha256", "");
            if (!expectedHash.isEmpty() && !expectedHash.equalsIgnoreCase(asset.sha256)) {
                throw new IOException("The restored JAR does not match the backup's recorded SHA-256.");
            }
            String restoredName = displayName + " (restored)";
            newProfileId = store.add(restoredName, gameTitle, inGameName, groupName);
            store.setJarAsset(newProfileId, null, asset);
            store.setSettingsJson(newProfileId, settings);

            File macroFile = new File(staging, "macros.properties");
            if (macroFile.isFile()) {
                Properties macroProperties = new Properties();
                try (InputStream input = new BufferedInputStream(new FileInputStream(macroFile))) {
                    macroProperties.load(input);
                }
                java.util.LinkedHashMap<String, String> macros = new java.util.LinkedHashMap<>();
                for (String name : macroProperties.stringPropertyNames()) {
                    macros.put(name, macroProperties.getProperty(name, ""));
                }
                MacroStore.importProfile(context, newProfileId, macros);
            }

            File sessionData = new File(staging, "session");
            if (sessionData.isDirectory()) {
                File target = SessionStorageLayout.ensureProfileRoot(context.getFilesDir(), newProfileId);
                copyDirectory(sessionData, target);
            }
            return newProfileId;
        } catch (Exception error) {
            if (newProfileId > 0L) {
                MacroStore.clearProfile(context, newProfileId);
                try {
                    File partialSession = SessionStorageLayout.profileRoot(
                            context.getFilesDir(), newProfileId);
                    deleteRecursively(partialSession);
                } catch (Exception ignored) {
                    // The profile record is still removed even if partial cleanup fails.
                }
                store.delete(newProfileId);
            }
            if (error instanceof IOException) throw (IOException) error;
            throw new IOException("Profile restore failed: " + error.getMessage(), error);
        } finally {
            deleteRecursively(staging);
        }
    }

    public static boolean isSafeEntryName(String name) {
        if (name == null || name.isEmpty() || name.startsWith("/") || name.startsWith("\\")) {
            return false;
        }
        String normalized = name.replace('\\', '/');
        if (normalized.contains("../") || normalized.equals("..")
                || normalized.contains("/..") || normalized.contains(":")) {
            return false;
        }
        return normalized.equals("profile.properties") || normalized.equals("macros.properties") || normalized.equals("game.jar")
                || normalized.equals("session") || normalized.startsWith("session/");
    }

    private static void extractArchive(ContentResolver resolver, Uri source, File staging)
            throws IOException {
        InputStream raw = resolver.openInputStream(source);
        if (raw == null) throw new IOException("The selected backup cannot be read.");
        long total = 0L;
        int entries = 0;
        String stagingPath = staging.getCanonicalPath() + File.separator;
        try (ZipInputStream zip = new ZipInputStream(new BufferedInputStream(raw))) {
            ZipEntry entry;
            byte[] buffer = new byte[BUFFER_SIZE];
            while ((entry = zip.getNextEntry()) != null) {
                if (++entries > MAX_ENTRIES || !isSafeEntryName(entry.getName())) {
                    throw new IOException("Backup contains too many or unsafe entries.");
                }
                File destination = new File(staging, entry.getName()).getCanonicalFile();
                if (!destination.getPath().startsWith(stagingPath)) {
                    throw new IOException("Backup entry escapes the restore directory.");
                }
                if (entry.isDirectory()) {
                    if (!destination.isDirectory() && !destination.mkdirs()) {
                        throw new IOException("Unable to create restore directory.");
                    }
                } else {
                    File parent = destination.getParentFile();
                    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
                        throw new IOException("Unable to create restore subdirectory.");
                    }
                    try (OutputStream output = new BufferedOutputStream(new FileOutputStream(destination))) {
                        int read;
                        while ((read = zip.read(buffer)) != -1) {
                            total += read;
                            if (total > MAX_ARCHIVE_BYTES) {
                                throw new IOException("Expanded backup exceeds the 1 GB safety limit.");
                            }
                            output.write(buffer, 0, read);
                        }
                    }
                }
                zip.closeEntry();
            }
        }
    }

    private static void addDirectory(ZipOutputStream zip, File root, File current, String prefix)
            throws IOException {
        File[] children = current.listFiles();
        if (children == null) return;
        for (File child : children) {
            File canonical = child.getCanonicalFile();
            if (!canonical.getPath().startsWith(root.getCanonicalPath() + File.separator)) {
                throw new IOException("Session data contains a path outside its profile directory.");
            }
            if (child.isDirectory()) {
                addDirectory(zip, root, child, prefix);
            } else if (child.isFile()) {
                String rootPath = root.getCanonicalPath() + File.separator;
                String childPath = child.getCanonicalPath();
                String relative = childPath.substring(rootPath.length())
                        .replace(File.separatorChar, '/');
                addFile(zip, child, prefix + relative);
            }
        }
    }

    private static void addFile(ZipOutputStream zip, File file, String entryName)
            throws IOException {
        if (!file.isFile()) throw new IOException("Backup source file is missing: " + file.getName());
        zip.putNextEntry(new ZipEntry(entryName));
        try (InputStream input = new BufferedInputStream(new FileInputStream(file))) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int read;
            while ((read = input.read(buffer)) != -1) zip.write(buffer, 0, read);
        }
        zip.closeEntry();
    }

    private static void copyDirectory(File source, File destination) throws IOException {
        if (!destination.isDirectory() && !destination.mkdirs()) {
            throw new IOException("Unable to prepare restored session storage.");
        }
        File[] files = source.listFiles();
        if (files == null) return;
        for (File file : files) {
            File target = new File(destination, file.getName());
            if (file.isDirectory()) copyDirectory(file, target);
            else if (file.isFile()) {
                try (InputStream input = new BufferedInputStream(new FileInputStream(file));
                     OutputStream output = new BufferedOutputStream(new FileOutputStream(target))) {
                    byte[] buffer = new byte[BUFFER_SIZE];
                    int count;
                    while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
                }
            }
        }
    }

    private static void deleteRecursively(File file) {
        if (file == null || !file.exists()) return;
        File[] children = file.listFiles();
        if (children != null) for (File child : children) deleteRecursively(child);
        file.delete();
    }

    private static String safeValue(String value) {
        return value == null ? "" : value;
    }

    private static String bounded(String value, String fallback, int maxLength) {
        if (value == null) return fallback;
        String trimmed = value.trim();
        return trimmed.length() > maxLength ? trimmed.substring(0, maxLength) : trimmed;
    }
}
