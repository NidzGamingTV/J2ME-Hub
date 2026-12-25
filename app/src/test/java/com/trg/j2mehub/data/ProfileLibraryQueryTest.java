package com.trg.j2mehub.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

public final class ProfileLibraryQueryTest {
    private static AccountProfile profile(long id, String name, String game,
                                           String ign, String group, long createdAt) {
        return new AccountProfile(id, name, game, ign, null, null, null, null,
                0L, createdAt, group, "{}");
    }

    @Test
    public void searchesAccountNameGameTitleIgnAndGroupCaseInsensitively() {
        AccountProfile account = profile(1L, "Farm Account", "KnightAge Online",
                "EchoKnight", "Night Shift", 1L);
        List<AccountProfile> source = Collections.singletonList(account);

        assertEquals(1, ProfileLibraryQuery.filterAndSort(source, "FARM", "",
                ProfileLibraryQuery.SortMode.RECENT).size());
        assertEquals(1, ProfileLibraryQuery.filterAndSort(source, "knightage", "",
                ProfileLibraryQuery.SortMode.RECENT).size());
        assertEquals(1, ProfileLibraryQuery.filterAndSort(source, "echoknight", "",
                ProfileLibraryQuery.SortMode.RECENT).size());
        assertEquals(1, ProfileLibraryQuery.filterAndSort(source, "NIGHT SHIFT", "",
                ProfileLibraryQuery.SortMode.RECENT).size());
        assertTrue(ProfileLibraryQuery.filterAndSort(source, "missing", "",
                ProfileLibraryQuery.SortMode.RECENT).isEmpty());
    }

    @Test
    public void searchAndGroupFilterAreAppliedTogether() {
        AccountProfile first = profile(1L, "Farm One", "KnightAge", "One",
                "Main", 1L);
        AccountProfile second = profile(2L, "Farm Two", "KnightAge", "Two",
                "Alt", 2L);
        List<AccountProfile> result = ProfileLibraryQuery.filterAndSort(
                Arrays.asList(first, second), "farm", "main",
                ProfileLibraryQuery.SortMode.RECENT);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).id);
    }

    @Test
    public void sortsNewestFirstAndSupportsAlphabeticalModes() {
        AccountProfile zulu = profile(1L, "Zulu", "KnightAge", "Z",
                "Farm", 10L);
        AccountProfile alpha = profile(2L, "Alpha", "Another Game", "A",
                "Main", 5L);
        AccountProfile beta = profile(3L, "Beta", "KnightAge", "B",
                "Alt", 20L);
        List<AccountProfile> source = Arrays.asList(alpha, beta, zulu);

        List<AccountProfile> recent = ProfileLibraryQuery.filterAndSort(
                source, "", "", ProfileLibraryQuery.SortMode.RECENT);
        assertEquals(3L, recent.get(0).id);
        assertEquals(1L, recent.get(1).id);

        List<AccountProfile> byName = ProfileLibraryQuery.filterAndSort(
                source, "", "", ProfileLibraryQuery.SortMode.ACCOUNT_NAME);
        assertEquals(2L, byName.get(0).id);
        assertEquals(3L, byName.get(1).id);

        List<AccountProfile> byGame = ProfileLibraryQuery.filterAndSort(
                source, "", "", ProfileLibraryQuery.SortMode.GAME_TITLE);
        assertEquals(2L, byGame.get(0).id);

        List<AccountProfile> byGroup = ProfileLibraryQuery.filterAndSort(
                source, "", "", ProfileLibraryQuery.SortMode.GROUP_NAME);
        assertEquals(3L, byGroup.get(0).id);
    }

    @Test
    public void handlesNullInputsAndEmptySearch() {
        assertTrue(ProfileLibraryQuery.filterAndSort(null, null, null, null).isEmpty());
        AccountProfile account = profile(1L, "Account", "Game", "IGN", "", 1L);
        assertEquals(1, ProfileLibraryQuery.filterAndSort(
                Collections.singletonList(account), "  ", "", null).size());
    }
}
