package com.trg.j2mehub.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Local-only search, group filtering and sorting for the saved profile library. */
public final class ProfileLibraryQuery {
    public enum SortMode {
        RECENT("Recently added", "Recent"),
        ACCOUNT_NAME("Account name A–Z", "Name"),
        GAME_TITLE("Game title A–Z", "Game"),
        GROUP_NAME("Account group A–Z", "Group");

        private final String label;
        private final String shortLabel;

        SortMode(String label, String shortLabel) {
            this.label = label;
            this.shortLabel = shortLabel;
        }

        public String getLabel() {
            return label;
        }

        public String getShortLabel() {
            return shortLabel;
        }
    }

    private ProfileLibraryQuery() { }

    public static List<AccountProfile> filterAndSort(List<AccountProfile> source,
                                                      String query,
                                                      String groupFilter,
                                                      SortMode sortMode) {
        List<AccountProfile> result = new ArrayList<>();
        if (source == null || source.isEmpty()) return result;

        String normalizedQuery = normalize(query);
        String normalizedGroup = normalize(groupFilter);
        for (AccountProfile profile : source) {
            if (profile == null) continue;
            if (!normalizedGroup.isEmpty()
                    && !normalize(profile.groupName).equals(normalizedGroup)) {
                continue;
            }
            if (!matches(profile, normalizedQuery)) continue;
            result.add(profile);
        }

        SortMode safeMode = sortMode == null ? SortMode.RECENT : sortMode;
        Collections.sort(result, comparatorFor(safeMode));
        return result;
    }

    private static boolean matches(AccountProfile profile, String query) {
        if (query.isEmpty()) return true;
        return contains(profile.displayName, query)
                || contains(profile.gameTitle, query)
                || contains(profile.inGameName, query)
                || contains(profile.groupName, query);
    }

    private static boolean contains(String value, String query) {
        return normalize(value).contains(query);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static Comparator<AccountProfile> comparatorFor(SortMode mode) {
        return new Comparator<AccountProfile>() {
            @Override
            public int compare(AccountProfile left, AccountProfile right) {
                int result;
                switch (mode) {
                    case ACCOUNT_NAME:
                        result = compareText(left.displayName, right.displayName);
                        if (result == 0) result = compareText(left.gameTitle, right.gameTitle);
                        break;
                    case GAME_TITLE:
                        result = compareText(left.gameTitle, right.gameTitle);
                        if (result == 0) result = compareText(left.displayName, right.displayName);
                        break;
                    case GROUP_NAME:
                        result = compareText(left.groupName, right.groupName);
                        if (result == 0) result = compareText(left.displayName, right.displayName);
                        break;
                    case RECENT:
                    default:
                        result = 0;
                        break;
                }
                if (result != 0) return result;
                int recent = Long.compare(right.createdAt, left.createdAt);
                if (recent != 0) return recent;
                return Long.compare(right.id, left.id);
            }
        };
    }

    private static int compareText(String left, String right) {
        return normalize(left).compareTo(normalize(right));
    }
}
