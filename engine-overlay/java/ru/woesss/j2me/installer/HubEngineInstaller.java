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

            if (status == AppInstaller.STATUS_NEW || status == AppInstaller.STATUS_NEWEST) {
                Single.<Integer>create(installer::install)
                        .subscribeOn(Schedulers.io())
                        .blockingGet();
            } else if (status != AppInstaller.STATUS_EQUAL) {
                throw new IOException("Unsupported J2ME installer status: " + status);
            }

            AppItem item = installer.getExistsApp();
            if (item == null || item.getPathExt() == null) {
                throw new IOException("J2ME engine did not return the installed game path.");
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
