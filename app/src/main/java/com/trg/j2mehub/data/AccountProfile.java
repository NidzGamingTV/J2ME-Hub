package com.trg.j2mehub.data;

public final class AccountProfile {
    public final long id;
    public final String displayName;
    public final String gameTitle;
    public final String inGameName;
    public final String jarUri;
    public final String jarAssetSha256;
    public final String jarFilePath;
    public final String jarFileName;
    public final long jarSizeBytes;
    public final long createdAt;

    public AccountProfile(long id, String displayName, String gameTitle,
                          String inGameName, String jarUri, String jarAssetSha256,
                          String jarFilePath, String jarFileName,
                          long jarSizeBytes, long createdAt) {
        this.id = id;
        this.displayName = displayName;
        this.gameTitle = gameTitle;
        this.inGameName = inGameName;
        this.jarUri = jarUri;
        this.jarAssetSha256 = jarAssetSha256;
        this.jarFilePath = jarFilePath;
        this.jarFileName = jarFileName;
        this.jarSizeBytes = jarSizeBytes;
        this.createdAt = createdAt;
    }

    public boolean hasJarAttached() {
        return (jarAssetSha256 != null && !jarAssetSha256.trim().isEmpty()) ||
                (jarUri != null && !jarUri.trim().isEmpty());
    }

    public boolean hasPrivateJarCopy() {
        return jarAssetSha256 != null && !jarAssetSha256.trim().isEmpty() &&
                jarFilePath != null && !jarFilePath.trim().isEmpty();
    }
}
