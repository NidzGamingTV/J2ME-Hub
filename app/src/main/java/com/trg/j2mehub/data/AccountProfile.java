package com.trg.j2mehub.data;

public final class AccountProfile {
    public final long id;
    public final String displayName;
    public final String gameTitle;
    public final String inGameName;
    public final String jarUri;
    public final long createdAt;

    public AccountProfile(long id, String displayName, String gameTitle,
                          String inGameName, String jarUri, long createdAt) {
        this.id = id;
        this.displayName = displayName;
        this.gameTitle = gameTitle;
        this.inGameName = inGameName;
        this.jarUri = jarUri;
        this.createdAt = createdAt;
    }

    public boolean hasJarAttached() {
        return jarUri != null && !jarUri.trim().isEmpty();
    }
}
