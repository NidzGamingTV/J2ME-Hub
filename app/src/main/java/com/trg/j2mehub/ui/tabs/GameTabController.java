package com.trg.j2mehub.ui.tabs;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Owns the ordered set of account tabs shown inside the single Hub Activity.
 *
 * This class deliberately has no Android Activity, Service, process, or J2ME
 * engine dependency. A host Activity observes its snapshots and connects the
 * selected profile to a separately implemented in-process session host.
 */
public final class GameTabController {
    private final LinkedHashMap<Long, GameTab> tabs = new LinkedHashMap<>();
    private long activeProfileId;
    private long maximizedProfileId;

    /** Opens a profile as a tab, selecting it; duplicate profile IDs are reused. */
    public synchronized GameTab open(long profileId, String title) {
        GameTab tab = new GameTab(profileId, title);
        tabs.put(profileId, tab);
        activeProfileId = profileId;
        if (maximizedProfileId != profileId) maximizedProfileId = 0L;
        return tab;
    }

    /** Selects an already-open tab. Returns false when the profile is not open. */
    public synchronized boolean select(long profileId) {
        if (!tabs.containsKey(profileId)) return false;
        activeProfileId = profileId;
        if (maximizedProfileId != profileId) maximizedProfileId = 0L;
        return true;
    }

    /** Makes one open tab fill the game area. Only one tab may be maximized. */
    public synchronized boolean maximize(long profileId) {
        if (!tabs.containsKey(profileId)) return false;
        activeProfileId = profileId;
        maximizedProfileId = profileId;
        return true;
    }

    /** Returns to the Hub without closing the selected tab or its worker. */
    public synchronized void minimize() {
        maximizedProfileId = 0L;
    }

    public synchronized boolean isMaximized() {
        return maximizedProfileId > 0L && tabs.containsKey(maximizedProfileId);
    }

    public synchronized boolean isMaximized(long profileId) {
        return profileId > 0L && maximizedProfileId == profileId
                && tabs.containsKey(profileId);
    }

    public synchronized long getMaximizedProfileId() {
        return isMaximized() ? maximizedProfileId : 0L;
    }

    /**
     * Closes a tab without touching its saved account, JAR, RMS, or game data.
     * When the active tab closes, the tab to its right becomes active; if there
     * is no right-hand tab, the last remaining tab becomes active.
     */
    public synchronized boolean close(long profileId) {
        if (!tabs.containsKey(profileId)) return false;

        int formerIndex = indexOf(profileId);
        boolean closingActive = activeProfileId == profileId;
        tabs.remove(profileId);
        if (maximizedProfileId == profileId) maximizedProfileId = 0L;

        if (tabs.isEmpty()) {
            activeProfileId = 0L;
            maximizedProfileId = 0L;
        } else if (closingActive) {
            int nextIndex = Math.min(formerIndex, tabs.size() - 1);
            activeProfileId = profileIdAt(nextIndex);
        }
        return true;
    }

    public synchronized void closeAll() {
        tabs.clear();
        activeProfileId = 0L;
        maximizedProfileId = 0L;
    }

    public synchronized boolean isOpen(long profileId) {
        return tabs.containsKey(profileId);
    }

    public synchronized int size() {
        return tabs.size();
    }

    public synchronized long getActiveProfileId() {
        return activeProfileId;
    }

    public synchronized GameTab getActiveTab() {
        return tabs.get(activeProfileId);
    }

    /** Returns an immutable copy in stable tab order. */
    public synchronized List<GameTab> getTabs() {
        return Collections.unmodifiableList(new ArrayList<>(tabs.values()));
    }

    /** Captures tab order and selection for Activity/process-state persistence. */
    public synchronized SavedState saveState() {
        return new SavedState(new ArrayList<>(tabs.values()), activeProfileId, maximizedProfileId);
    }

    /** Restores tab metadata only; it does not start game sessions. */
    public static GameTabController restore(SavedState state) {
        GameTabController controller = new GameTabController();
        if (state == null) return controller;

        for (GameTab tab : state.tabs) {
            if (tab != null) {
                controller.tabs.put(tab.getProfileId(), tab);
            }
        }

        long selected = state.activeProfileId;
        if (controller.tabs.containsKey(selected)) {
            controller.activeProfileId = selected;
        } else if (!controller.tabs.isEmpty()) {
            controller.activeProfileId = controller.profileIdAt(0);
        }
        if (controller.tabs.containsKey(state.maximizedProfileId)) {
            controller.maximizedProfileId = state.maximizedProfileId;
            controller.activeProfileId = state.maximizedProfileId;
        }
        return controller;
    }

    private int indexOf(long profileId) {
        int index = 0;
        for (Long id : tabs.keySet()) {
            if (id == profileId) return index;
            index++;
        }
        return -1;
    }

    private long profileIdAt(int requestedIndex) {
        int index = 0;
        for (Map.Entry<Long, GameTab> entry : tabs.entrySet()) {
            if (index == requestedIndex) return entry.getKey();
            index++;
        }
        throw new IndexOutOfBoundsException("Tab index " + requestedIndex);
    }

    public static final class SavedState {
        private final List<GameTab> tabs;
        private final long activeProfileId;
        private final long maximizedProfileId;

        SavedState(List<GameTab> tabs, long activeProfileId, long maximizedProfileId) {
            this.tabs = Collections.unmodifiableList(new ArrayList<>(tabs));
            this.activeProfileId = activeProfileId;
            this.maximizedProfileId = maximizedProfileId;
        }

        SavedState(List<GameTab> tabs, long activeProfileId) {
            this(tabs, activeProfileId, 0L);
        }

        public List<GameTab> getTabs() {
            return tabs;
        }

        public long getActiveProfileId() {
            return activeProfileId;
        }

        public long getMaximizedProfileId() {
            return maximizedProfileId;
        }
    }
}
