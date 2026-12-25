package com.trg.j2mehub.data;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Central, app-private catalog for source JARs and their one-time J2ME conversion.
 * A profile references a Vault entry; it never owns the source archive.
 */
public final class GameVault {
    private static final String DIRECTORY_NAME = "game-vault";
    private static final String METADATA_DIRECTORY = ".metadata";
    private static final String PREPARED_DIRECTORY = ".prepared";
    private static final long MAX_ARCHIVE_BYTES = 256L * 1024L * 1024L;
    private final Context appContext;

    public GameVault(Context context) {
        if (context == null) throw new IllegalArgumentException("Context is required.");
        appContext = context.getApplicationContext();
    }

    public GameAsset importJarFile(File file) throws IOException {
        if (file == null || !file.isFile()) {
            throw new IOException("The backup does not contain a readable game JAR.");
        }
        return importJar(Uri.fromFile(file));
    }

    public GameAsset importJar(Uri uri) throws IOException {
        if (uri == null) throw new IOException("No JAR file was selected.");

        ContentResolver resolver = appContext.getContentResolver();
        String displayName = resolveDisplayName(resolver, uri);
        if (!displayName.toLowerCase(java.util.Locale.ROOT).endsWith(".jar")) {
            throw new IOException("Please select a .jar file.");
        }

        File vaultDir = getVaultDirectory();
        if (!vaultDir.isDirectory() && !vaultDir.mkdirs()) {
            throw new IOException("Unable to create the private Game Vault directory.");
        }

        MessageDigest digest = sha256Digest();
        File temp = File.createTempFile("import-", ".part", vaultDir);
        long totalBytes = 0L;
        boolean moved = false;
        try {
            InputStream raw = resolver.openInputStream(uri);
            if (raw == null) throw new IOException("The selected file provider returned no data.");
            try (InputStream input = new BufferedInputStream(raw);
                 BufferedOutputStream output = new BufferedOutputStream(new FileOutputStream(temp))) {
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
            if (destination.isFile() && destination.length() == totalBytes
                    && hash.equals(sha256File(destination))) {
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

            GameAsset asset = new GameAsset(hash, destination.getAbsolutePath(),
                    displayName, totalBytes);
            registerAsset(asset, "");
            return asset;
        } finally {
            if (!moved && temp.exists() && !temp.delete()) temp.deleteOnExit();
        }
    }

    /** Registers an older profile's already-imported raw JAR without copying it again. */
    public GameAsset registerExistingAsset(GameAsset asset, String fallbackTitle) throws IOException {
        validateHash(asset == null ? null : asset.sha256);
        File jar = new File(getVaultDirectory(), asset.sha256 + ".jar");
        if (!jar.isFile()) throw new IOException("The profile's source JAR is missing from Game Vault.");
        GameAsset registered = new GameAsset(asset.sha256, jar.getAbsolutePath(),
                asset.fileName, jar.length());
        registerAsset(registered, fallbackTitle);
        return registered;
    }

    public synchronized void registerAsset(GameAsset asset, String fallbackTitle) throws IOException {
        validateHash(asset == null ? null : asset.sha256);
        File jar = new File(getVaultDirectory(), asset.sha256 + ".jar");
        if (!jar.isFile()) throw new IOException("The source JAR is not stored in Game Vault.");
        File metadata = getMetadataFile(asset.sha256);
        if (metadata.isFile()) return;

        JSONObject json = new JSONObject();
        try {
            json.put("sha256", asset.sha256);
            json.put("fileName", safeName(asset.fileName));
            json.put("sizeBytes", jar.length());
            json.put("title", fallbackTitle == null ? "" : fallbackTitle.trim());
            json.put("vendor", "");
            json.put("version", "");
            json.put("appPath", "");
            json.put("converted", false);
            writeJsonAtomically(metadata, json);
        } catch (Exception error) {
            if (error instanceof IOException) throw (IOException) error;
            throw new IOException("Unable to save Game Vault metadata.", error);
        }
    }

    public synchronized void savePreparedGame(GameAsset asset,
                                               String title,
                                               String vendor,
                                               String version,
                                               String appPath) throws IOException {
        validateHash(asset == null ? null : asset.sha256);
        File source = getSourceJar(asset.sha256);
        if (source == null) throw new IOException("Game Vault source JAR is missing.");
        if (title == null || title.trim().isEmpty() || !isSafeAppPath(appPath)) {
            throw new IOException("The J2ME conversion returned invalid game metadata.");
        }

        JSONObject json = readMetadata(asset.sha256);
        try {
            json.put("sha256", asset.sha256);
            json.put("fileName", safeName(asset.fileName));
            json.put("sizeBytes", source.length());
            json.put("title", title.trim());
            json.put("vendor", vendor == null ? "" : vendor.trim());
            json.put("version", version == null ? "" : version.trim());
            json.put("appPath", appPath);
            json.put("converted", true);
            json.put("convertedAt", System.currentTimeMillis());
            writeJsonAtomically(getMetadataFile(asset.sha256), json);
        } catch (Exception error) {
            if (error instanceof IOException) throw (IOException) error;
            throw new IOException("Unable to save converted Game Vault metadata.", error);
        }

        VaultGame game = getGame(asset.sha256);
        if (game == null || !game.isSelectable()) {
            throw new IOException("Converted game files are incomplete; the Vault entry was not marked ready.");
        }
    }

    public VaultGame getGame(String sha256) throws IOException {
        validateHash(sha256);
        File source = getSourceJar(sha256);
        if (source == null) return null;

        JSONObject json = readMetadata(sha256);
        String fileName = json.optString("fileName", sha256.substring(0, 8) + ".jar");
        String title = json.optString("title", "");
        String vendor = json.optString("vendor", "");
        String version = json.optString("version", "");
        String appPath = json.optString("appPath", "");
        boolean converted = json.optBoolean("converted", false);
        GameAsset asset = new GameAsset(sha256, source.getAbsolutePath(), fileName, source.length());

        if (converted) {
            File appDir = getPreparedAppDirectory(sha256, appPath);
            converted = appDir != null
                    && new File(appDir, "converted.dex").isFile()
                    && new File(appDir, "converted.dex").length() > 0L
                    && new File(appDir, "res.jar").isFile()
                    && new File(appDir, "res.jar").length() > 0L
                    && new File(appDir, "converted.dex.conf").isFile()
                    && new File(appDir, "converted.dex.conf").length() > 0L;
        }
        return new VaultGame(asset, title, vendor, version, appPath, converted);
    }

    public List<VaultGame> listGames() throws IOException {
        File[] jars = getVaultDirectory().listFiles((dir, name) ->
                name.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        List<VaultGame> games = new ArrayList<>();
        if (jars == null) return games;
        for (File jar : jars) {
            String name = jar.getName();
            String hash = name.substring(0, name.length() - 4);
            if (!isValidHash(hash)) continue;
            VaultGame game = getGame(hash);
            if (game != null) games.add(game);
        }
        Collections.sort(games, new Comparator<VaultGame>() {
            @Override
            public int compare(VaultGame left, VaultGame right) {
                String leftTitle = left.title.toLowerCase(java.util.Locale.ROOT);
                String rightTitle = right.title.toLowerCase(java.util.Locale.ROOT);
                return leftTitle.compareTo(rightTitle);
            }
        });
        return games;
    }

    public File getPreparedGameRoot(String sha256) throws IOException {
        validateHash(sha256);
        File base = new File(getVaultDirectory(), PREPARED_DIRECTORY).getCanonicalFile();
        if (!base.isDirectory() && !base.mkdirs()) {
            throw new IOException("Unable to create the prepared Game Vault directory.");
        }
        File root = new File(base, sha256).getCanonicalFile();
        if (!base.equals(root.getParentFile())) {
            throw new IOException("Prepared game root escaped the Game Vault.");
        }
        return root;
    }

    public File getPreparedAppDirectory(String sha256, String appPath) throws IOException {
        if (!isSafeAppPath(appPath)) return null;
        File converted = new File(getPreparedGameRoot(sha256), "converted").getCanonicalFile();
        File app = new File(converted, appPath).getCanonicalFile();
        if (!converted.equals(app.getParentFile())) {
            throw new IOException("Converted game path escaped its Vault entry.");
        }
        return app;
    }

    public boolean isConverted(String sha256) throws IOException {
        VaultGame game = getGame(sha256);
        return game != null && game.isSelectable();
    }

    public synchronized boolean deleteGame(String sha256, List<AccountProfile> profiles)
            throws IOException {
        validateHash(sha256);
        if (profiles != null) {
            for (AccountProfile profile : profiles) {
                if (profile != null && sha256.equalsIgnoreCase(profile.jarAssetSha256)) {
                    throw new IOException("This game is assigned to profile '" + profile.displayName
                            + "'. Change or remove that profile's game before deleting it.");
                }
            }
        }
        File source = getSourceJar(sha256);
        if (source == null) return false;
        File metadata = getMetadataFile(sha256);
        File prepared = getPreparedGameRoot(sha256);
        if (prepared.exists() && !deleteRecursively(prepared)) {
            throw new IOException("Unable to remove the converted Game Vault files.");
        }
        if (metadata.exists() && !deleteRecursively(metadata)) {
            throw new IOException("Unable to remove Game Vault metadata.");
        }
        if (!source.delete()) throw new IOException("Unable to remove the source JAR from Game Vault.");
        return true;
    }

    public File getVaultDirectory() {
        return new File(appContext.getFilesDir(), DIRECTORY_NAME);
    }

    private File getSourceJar(String sha256) {
        File file = new File(getVaultDirectory(), sha256 + ".jar");
        return file.isFile() ? file : null;
    }

    private File getMetadataFile(String sha256) throws IOException {
        validateHash(sha256);
        File base = new File(getVaultDirectory(), METADATA_DIRECTORY);
        if (!base.isDirectory() && !base.mkdirs()) {
            throw new IOException("Unable to create Game Vault metadata directory.");
        }
        return new File(base, sha256 + ".json");
    }

    private JSONObject readMetadata(String sha256) throws IOException {
        File metadata = getMetadataFile(sha256);
        if (!metadata.isFile()) return new JSONObject();
        try (java.io.BufferedReader reader = new java.io.BufferedReader(
                new java.io.FileReader(metadata))) {
            StringBuilder value = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) value.append(line);
            return new JSONObject(value.toString());
        } catch (Exception error) {
            throw new IOException("Game Vault metadata is unreadable for " + sha256, error);
        }
    }

    private static void writeJsonAtomically(File destination, JSONObject json) throws IOException {
        File temp = new File(destination.getParentFile(), destination.getName() + ".tmp");
        try (FileOutputStream output = new FileOutputStream(temp)) {
            output.write(json.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            output.flush();
            output.getFD().sync();
        }
        if (destination.exists() && !destination.delete()) {
            throw new IOException("Unable to replace Game Vault metadata.");
        }
        if (!temp.renameTo(destination)) throw new IOException("Unable to finalize Game Vault metadata.");
    }

    private static boolean deleteRecursively(File file) {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    if (!deleteRecursively(child)) return false;
                }
            }
        }
        return !file.exists() || file.delete();
    }

    private static String safeName(String name) {
        if (name == null || name.trim().isEmpty()) return "game.jar";
        return new File(name).getName();
    }

    private static boolean isSafeAppPath(String path) {
        return path != null && !path.trim().isEmpty() && !path.equals(".")
                && !path.equals("..") && !path.contains("/") && !path.contains("\\");
    }

    private static void validateHash(String hash) throws IOException {
        if (!isValidHash(hash)) throw new IOException("Invalid Game Vault SHA-256 identifier.");
    }

    private static boolean isValidHash(String hash) {
        if (hash == null || hash.length() != 64) return false;
        for (int i = 0; i < hash.length(); i++) {
            char c = hash.charAt(i);
            if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'))) return false;
        }
        return true;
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

    private static String sha256File(File file) throws IOException {
        MessageDigest digest = sha256Digest();
        try (InputStream input = new BufferedInputStream(new java.io.FileInputStream(file))) {
            byte[] buffer = new byte[32 * 1024];
            int count;
            while ((count = input.read(buffer)) != -1) digest.update(buffer, 0, count);
        }
        return toHex(digest.digest());
    }

    private static String toHex(byte[] bytes) {
        StringBuilder output = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            output.append(String.format(java.util.Locale.ROOT, "%02x", value & 0xff));
        }
        return output.toString();
    }
}
