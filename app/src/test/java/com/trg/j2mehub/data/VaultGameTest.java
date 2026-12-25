package com.trg.j2mehub.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class VaultGameTest {
    private static final String SHA =
            "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

    private static GameAsset asset() {
        return new GameAsset(SHA, "/private/game-vault/" + SHA + ".jar",
                "KnightAge.jar", 1024L);
    }

    @Test
    public void onlyConvertedGamesWithValidIdentifiersAndPathsAreSelectable() {
        assertTrue(new VaultGame(asset(), "KnightAge", "Nidz", "1.0",
                "hub_0123456789abcdef", true).isSelectable());
        assertFalse(new VaultGame(asset(), "KnightAge", "Nidz", "1.0",
                "", true).isSelectable());
        assertFalse(new VaultGame(asset(), "KnightAge", "Nidz", "1.0",
                "../outside", true).isSelectable());
        assertFalse(new VaultGame(asset(), "KnightAge", "Nidz", "1.0",
                "hub\\outside", true).isSelectable());
        assertFalse(new VaultGame(asset(), "KnightAge", "Nidz", "1.0",
                "hub_0123456789abcdef", false).isSelectable());
    }

    @Test
    public void displayNameCombinesGameTitleAndOriginalJarName() {
        VaultGame game = new VaultGame(asset(), "KnightAge Online", "Nidz",
                "1.0", "hub_0123456789abcdef", true);
        assertEquals("KnightAge Online · KnightAge.jar", game.displayName());
    }

    @Test
    public void titleFallsBackToJarNameWhenDescriptorTitleIsMissing() {
        VaultGame game = new VaultGame(asset(), "", "", "", "", false);
        assertEquals("KnightAge", game.title);
        assertFalse(game.isSelectable());
    }
}
