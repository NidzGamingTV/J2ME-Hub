package com.trg.j2mehub.ui.tabs;

/**
 * One saved J2ME Hub account represented as an in-Hub tab.
 *
 * A tab is a UI/session reference only. It does not own or launch an Android
 * Activity, Android task, process, or MIDlet by itself.
 */
public final class GameTab {
    private final long profileId;
    private final String title;

    public GameTab(long profileId, String title) {
        if (profileId <= 0L) {
            throw new IllegalArgumentException("Profile ID must be positive.");
        }
        this.profileId = profileId;
        String normalized = title == null ? "" : title.trim();
        this.title = normalized.isEmpty() ? "Account " + profileId : normalized;
    }

    public long getProfileId() {
        return profileId;
    }

    public String getTitle() {
        return title;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof GameTab)) return false;
        return profileId == ((GameTab) other).profileId;
    }

    @Override
    public int hashCode() {
        return Long.valueOf(profileId).hashCode();
    }

    @Override
    public String toString() {
        return "GameTab{profileId=" + profileId + ", title='" + title + "'}";
    }
}
