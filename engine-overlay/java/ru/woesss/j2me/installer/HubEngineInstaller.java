package ru.woesss.j2me.installer;

import android.app.Application;
import android.net.Uri;

import java.io.File;
import java.io.IOException;

import io.reactivex.Single;
import io.reactivex.schedulers.Schedulers;
import ru.playsoftware.j2meloader.applist.AppItem;
import ru.playsoftware.j2meloader.applist.AppListModel;
import ru.playsoftware.j2meloader.appsdb.AppRepository;
import ru.playsoftware.j2meloader.config.Config;
import ru.playsoftware.j2meloader.config.ProfileModel;
import ru.playsoftware.j2meloader.config.ProfilesManager;
import ru.playsoftware.j2meloader.util.FileUtils;

/**
 * Hub-owned adapter around the upstream J2ME Loader installer.
 * It installs each profile into its own private emulator work directory.
 */
public final class HubEngineInstaller {
    private HubEngineInstaller() { }

    public static InstalledGame installJar(
            Application application,
            File sessionRoot,
            File jarFile
    ) throws Exception {
        if (application == null) throw new IllegalArgumentException("Application is required.");
        if (sessionRoot == null) throw new IllegalArgumentException("Session root is required.");
        if (jarFile == null || !jarFile.isFile()) {
            throw new IOException("The private Game Vault JAR is missing.");
        }
        if (!jarFile.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".jar")) {
            throw new IOException("Only .jar files can be launched as J2ME games.");
        }
        if (!FileUtils.initWorkDir(sessionRoot)) {
            throw new IOException("Cannot create the profile's private emulator directory.");
        }

        Config.setSessionRoot(sessionRoot.getAbsolutePath());

        AppListModel model = new AppListModel();
        AppRepository repository = model.getAppRepository();
        try {
            AppInstaller installer = new AppInstaller(
                    null, Uri.fromFile(jarFile), application, repository);

            int status = Single.<Integer>create(installer::loadInfo)
                    .subscribeOn(Schedulers.io())
                    .blockingGet();

            if (status == AppInstaller.STATUS_NEED_JAD) {
                throw new IOException("This game needs a matching JAD descriptor before it can be installed.");
            }
            if (status == AppInstaller.STATUS_UNMATCHED) {
                throw new IOException("The selected JAR does not match the game's descriptor.");
            }
            if (status == AppInstaller.STATUS_OLDEST) {
                throw new IOException("The selected JAR is older than the version already installed for this profile.");
            }

            boolean newlyInstalled = status == AppInstaller.STATUS_NEW ||
                    status == AppInstaller.STATUS_NEWEST;
            File installedHashFile = new File(sessionRoot, ".j2mehub-installed-jar.sha256");
            String requestedHash = sha256(jarFile);
            boolean contentChanged = !requestedHash.equals(readText(installedHashFile));
            boolean mustInstall = status == AppInstaller.STATUS_NEW ||
                    status == AppInstaller.STATUS_NEWEST ||
                    (status == AppInstaller.STATUS_EQUAL && contentChanged);

            if (status != AppInstaller.STATUS_NEW &&
                    status != AppInstaller.STATUS_NEWEST &&
                    status != AppInstaller.STATUS_EQUAL) {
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

            // For a brand-new JAR, getExistsApp() is intentionally null until
            // AppInstaller.install() creates the AppItem. Resolve it only after
            // installation has completed.
            AppItem item = installer.getExistsApp();
            if (item == null || item.getPathExt() == null) {
                throw new IOException("J2ME installation completed without an app catalogue entry.");
            }

            if (mustInstall) {
                // AppInstaller queues its Room insert asynchronously. Wait for the
                // per-profile catalogue row before closing the repository so a
                // later launch can reuse the converted game instead of re-dexing it.
                AppItem persisted = null;
                for (int attempt = 0; attempt < 50 && persisted == null; attempt++) {
                    persisted = repository.get(item.getTitle(), item.getAuthor());
                    if (persisted == null) Thread.sleep(100L);
                }
                if (persisted == null) {
                    throw new IOException("The converted JAR was written, but the profile game catalogue did not save it.");
                }
                item = persisted;
                writeTextAtomically(installedHashFile, requestedHash);
            }

            File installedGameDir = new File(item.getPathExt());
            if (!installedGameDir.isDirectory()) {
                throw new IOException("J2ME engine reported an installed game path that does not exist: " +
                        installedGameDir.getAbsolutePath());
            }

            File configDir = new File(Config.getConfigsDir(), item.getPath());
            if (!configDir.isDirectory() && !configDir.mkdirs()) {
                throw new IOException("Cannot create account-specific emulator configuration.");
            }
            File configFile = new File(configDir, "config.json");
            if (!configFile.isFile()) {
                if (!ProfilesManager.saveConfig(new ProfileModel(configDir))) {
                    throw new IOException("Unable to create default emulator settings for this account.");
                }
            }

            return new InstalledGame(item.getTitle(), item.getPathExt(), sessionRoot.getAbsolutePath());
        } finally {
            repository.close();
        }
    }

    private static String sha256(File file) throws Exception {
        java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
        try (java.io.InputStream input = new java.io.BufferedInputStream(
                new java.io.FileInputStream(file))) {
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
            throw new IOException("Cannot replace installed-JAR fingerprint.");
        }
        if (!temp.renameTo(destination)) {
            throw new IOException("Cannot save installed-JAR fingerprint.");
        }
    }

    public static final class InstalledGame {
        public final String title;
        public final String appDirectory;
        public final String sessionRoot;

        InstalledGame(String title, String appDirectory, String sessionRoot) {
            this.title = title;
            this.appDirectory = appDirectory;
            this.sessionRoot = sessionRoot;
        }
    }
}
