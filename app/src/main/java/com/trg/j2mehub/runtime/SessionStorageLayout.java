package com.trg.j2mehub.runtime;

import java.io.File;
import java.io.IOException;

/**
 * Canonical, profile-scoped storage roots for J2ME runtime data.
 *
 * Every worker process receives one root. The upstream engine derives its
 * filesystem, RMS, cache, and configuration roots from this directory.
 */
public final class SessionStorageLayout {
    private static final String ROOT_DIRECTORY = "sessions";
    private static final String PROFILE_PREFIX = "profile_";

    private SessionStorageLayout() {}

    public static File profileRoot(File appFilesDirectory, long profileId) throws IOException {
        if (appFilesDirectory == null) {
            throw new IllegalArgumentException("Application files directory is required.");
        }
        if (profileId <= 0L) {
            throw new IllegalArgumentException("Profile ID must be positive.");
        }

        File base = new File(appFilesDirectory, ROOT_DIRECTORY).getCanonicalFile();
        File root = new File(base, PROFILE_PREFIX + profileId).getCanonicalFile();
        String basePath = base.getPath() + File.separator;
        if (!root.getPath().startsWith(basePath)) {
            throw new IOException("Profile session root escaped the Hub sessions directory.");
        }
        return root;
    }

    public static File ensureProfileRoot(File appFilesDirectory, long profileId)
            throws IOException {
        File root = profileRoot(appFilesDirectory, profileId);
        if (!root.isDirectory() && !root.mkdirs()) {
            throw new IOException("Unable to create isolated session storage for profile "
                    + profileId + ".");
        }
        if (!root.isDirectory()) {
            throw new IOException("Profile session storage is not a directory: " + root);
        }
        return root;
    }
}
