package ru.woesss.j2me.installer;

import android.app.Application;
import android.net.Uri;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import io.reactivex.Single;
import io.reactivex.schedulers.Schedulers;
import ru.playsoftware.j2meloader.applist.AppItem;
import ru.playsoftware.j2meloader.applist.AppListModel;
import ru.playsoftware.j2meloader.appsdb.AppRepository;
import ru.playsoftware.j2meloader.config.Config;
import ru.playsoftware.j2meloader.config.ProfileModel;
import ru.playsoftware.j2meloader.config.ProfilesManager;
import ru.playsoftware.j2meloader.util.FileUtils;
import com.trg.j2mehub.data.VaultGame;

/**
 * Hub-owned adapter around the upstream J2ME Loader installer.
 *
 * JAR conversion is performed once in a hash-scoped Game Vault directory.
 * Workers load that immutable converted directory directly; their configuration
 * and RMS/data roots remain isolated under each profile session directory.
 */
public final class HubEngineInstaller {
    private HubEngineInstaller() { }

    /** Performs the expensive JAR inspection and dex conversion for one Vault entry. */
    public static synchronized InstalledGame installJar(
            Application application,
            File preparedVaultRoot,
            File jarFile
    ) throws Exception {
        if (application == null) throw new IllegalArgumentException("Application is required.");
        if (preparedVaultRoot == null) throw new IllegalArgumentException("Vault conversion root is required.");
        if (jarFile == null || !jarFile.isFile()) {
            throw new IOException("The private Game Vault JAR is missing.");
        }
        if (!jarFile.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".jar")) {
            throw new IOException("Only .jar files can be converted as J2ME games.");
        }
        if (!FileUtils.initWorkDir(preparedVaultRoot)) {
            throw new IOException("Cannot create the Game Vault conversion directory.");
        }

        Config.setSessionRoot(preparedVaultRoot.getAbsolutePath());
        AppListModel model = new AppListModel();
        AppRepository repository = model.getAppRepository();
        try {
            AppInstaller installer = new AppInstaller(
                    null, Uri.fromFile(jarFile), application, repository);
            int status = Single.<Integer>create(installer::loadInfo)
                    .subscribeOn(Schedulers.io())
                    .blockingGet();

            if (status == AppInstaller.STATUS_NEED_JAD) {
                throw new IOException("This game needs a matching JAD descriptor before it can be converted.");
            }
            if (status == AppInstaller.STATUS_UNMATCHED) {
                throw new IOException("The selected JAR does not match the game's descriptor.");
            }
            if (status == AppInstaller.STATUS_OLDEST) {
                throw new IOException("The selected JAR is older than the converted Vault version.");
            }

            File installedHashFile = new File(preparedVaultRoot, ".j2mehub-installed-jar.sha256");
            String requestedHash = sha256(jarFile);
            AppItem existingItem = installer.getExistsApp();
            boolean contentChanged = !requestedHash.equals(readText(installedHashFile));
            boolean convertedFilesMissing = existingItem == null
                    || !hasConvertedFiles(new File(existingItem.getPathExt()));
            boolean mustInstall = status == AppInstaller.STATUS_NEW
                    || status == AppInstaller.STATUS_NEWEST
                    || (status == AppInstaller.STATUS_EQUAL && (contentChanged || convertedFilesMissing));

            if (status != AppInstaller.STATUS_NEW
                    && status != AppInstaller.STATUS_NEWEST
                    && status != AppInstaller.STATUS_EQUAL) {
                throw new IOException("Unsupported J2ME installer status: " + status);
            }

            if (mustInstall) {
                int installStatus = Single.<Integer>create(installer::install)
                        .subscribeOn(Schedulers.io())
                        .blockingGet();
                if (installStatus != AppInstaller.STATUS_SUCCESS) {
                    throw new IOException("J2ME conversion did not complete. Installer status: " + installStatus);
                }
            }

            // New AppItem rows are inserted asynchronously by the upstream installer.
            AppItem item = installer.getExistsApp();
            if (item == null) {
                throw new IOException("J2ME conversion completed without an app catalogue entry.");
            }
            if (mustInstall) {
                AppItem persisted = awaitCatalogueEntry(repository, item.getTitle(), item.getAuthor());
                if (persisted == null) {
                    throw new IOException("The converted JAR was written, but the Vault game catalogue did not save it.");
                }
                item = persisted;
                writeTextAtomically(installedHashFile, requestedHash);
            }

            File installedGameDir = new File(item.getPathExt());
            validateConvertedDirectory(installedGameDir);
            ensureProfileConfig(item.getPath());
            return toInstalledGame(item.getTitle(), installedGameDir, preparedVaultRoot,
                    item.getPath(), item.getAuthor(), item.getVersion());
        } finally {
            repository.close();
        }
    }

    /**
     * Attaches a pre-converted Vault game to one profile without invoking dex2jar
     * or copying the converted application. The worker references the immutable
     * Vault directory directly, while profile configuration and RMS remain private.
     */
    public static synchronized InstalledGame installVaultGame(
            Application application,
            File sessionRoot,
            File preparedVaultRoot,
            VaultGame game
    ) throws Exception {
        if (application == null) throw new IllegalArgumentException("Application is required.");
        if (sessionRoot == null || preparedVaultRoot == null) {
            throw new IllegalArgumentException("Profile and Vault directories are required.");
        }
        if (game == null || !game.isSelectable() || !isSafeAppPath(game.appPath)) {
            throw new IOException("Choose a converted game from Game Vault before launching this profile.");
        }

        File preparedConvertedRoot = new File(preparedVaultRoot, "converted").getCanonicalFile();
        File sourceDirectory = new File(preparedConvertedRoot, game.appPath).getCanonicalFile();
        if (!preparedConvertedRoot.equals(sourceDirectory.getParentFile())) {
            throw new IOException("Converted game path escaped its Game Vault entry.");
        }
        validateConvertedDirectory(sourceDirectory);

        if (!FileUtils.initWorkDir(sessionRoot)) {
            throw new IOException("Cannot create the profile's private emulator directory.");
        }
        Config.setSessionRoot(sessionRoot.getAbsolutePath());

        // Converted JAR assets are immutable and shared directly from Game Vault.
        // Only per-profile config/RMS directories are created under the session root.
        // This avoids copying a large converted.dex/res.jar pair at every first launch.
        ensureProfileConfig(game.appPath);
        return toInstalledGame(game.title, sourceDirectory, sessionRoot,
                game.appPath, game.vendor, game.version);
    }

    private static AppItem awaitCatalogueEntry(AppRepository repository,
                                                String title,
                                                String vendor) throws Exception {
        AppItem persisted = null;
        for (int attempt = 0; attempt < 50 && persisted == null; attempt++) {
            persisted = repository.get(title, vendor);
            if (persisted == null) Thread.sleep(100L);
        }
        return persisted;
    }

    private static void ensureProfileConfig(String appPath) throws IOException {
        File configDir = new File(Config.getConfigsDir(), appPath);
        if (!configDir.isDirectory() && !configDir.mkdirs()) {
            throw new IOException("Cannot create account-specific emulator configuration.");
        }
        File configFile = new File(configDir, "config.json");
        if (!configFile.isFile() && !ProfilesManager.saveConfig(new ProfileModel(configDir))) {
            throw new IOException("Unable to create default emulator settings for this account.");
        }
    }

    private static InstalledGame toInstalledGame(String title, File directory, File root,
                                                   String appPath, String vendor, String version) {
        return new InstalledGame(title, directory.getAbsolutePath(),
                root.getAbsolutePath(), appPath, vendor, version);
    }

    private static boolean hasConvertedFiles(File directory) {
        return directory != null && directory.isDirectory()
                && new File(directory, "converted.dex").isFile()
                && new File(directory, "converted.dex").length() > 0L
                && new File(directory, "res.jar").isFile()
                && new File(directory, "res.jar").length() > 0L
                && new File(directory, "converted.dex.conf").isFile()
                && new File(directory, "converted.dex.conf").length() > 0L;
    }

    private static void validateConvertedDirectory(File directory) throws IOException {
        if (!hasConvertedFiles(directory)) {
            throw new IOException("The Vault entry does not contain a complete converted J2ME game.");
        }
    }

    private static boolean isSafeAppPath(String path) {
        return path != null && !path.trim().isEmpty() && !path.equals(".")
                && !path.equals("..") && !path.contains("/") && !path.contains("\\");
    }

    private static String sha256(File file) throws Exception {
        java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
        try (InputStream input = new BufferedInputStream(new FileInputStream(file))) {
            byte[] buffer = new byte[32 * 1024];
            int count;
            while ((count = input.read(buffer)) != -1) digest.update(buffer, 0, count);
        }
        StringBuilder result = new StringBuilder(64);
        for (byte value : digest.digest()) {
            result.append(String.format(java.util.Locale.ROOT, "%02x", value & 0xff));
        }
        return result.toString();
    }

    private static String readText(File file) throws IOException {
        if (!file.isFile()) return "";
        try (java.io.BufferedReader reader = new java.io.BufferedReader(
                new java.io.FileReader(file))) {
            String line = reader.readLine();
            return line == null ? "" : line.trim();
        }
    }

    private static void writeTextAtomically(File destination, String value) throws IOException {
        File temp = new File(destination.getParentFile(), destination.getName() + ".tmp");
        try (java.io.FileWriter writer = new java.io.FileWriter(temp, false)) {
            writer.write(value);
            writer.write("\n");
            writer.flush();
        }
        if (destination.exists() && !destination.delete()) {
            throw new IOException("Cannot replace the prepared-game fingerprint.");
        }
        if (!temp.renameTo(destination)) {
            throw new IOException("Cannot save the prepared-game fingerprint.");
        }
    }

    public static final class InstalledGame {
        public final String title;
        public final String appDirectory;
        public final String sessionRoot;
        public final String appPath;
        public final String vendor;
        public final String version;

        InstalledGame(String title, String appDirectory, String sessionRoot,
                      String appPath, String vendor, String version) {
            this.title = title;
            this.appDirectory = appDirectory;
            this.sessionRoot = sessionRoot;
            this.appPath = appPath;
            this.vendor = vendor;
            this.version = version;
        }
    }
}
