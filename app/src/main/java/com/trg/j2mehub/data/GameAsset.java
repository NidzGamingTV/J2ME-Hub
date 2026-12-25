package com.trg.j2mehub.data;

/** Immutable app-private copy of a JAR stored in the Game Vault. */
public final class GameAsset {
    public final String sha256;
    public final String filePath;
    public final String fileName;
    public final long sizeBytes;

    public GameAsset(String sha256, String filePath, String fileName, long sizeBytes) {
        this.sha256 = sha256;
        this.filePath = filePath;
        this.fileName = fileName;
        this.sizeBytes = sizeBytes;
    }
}
