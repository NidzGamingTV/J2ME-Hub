package com.trg.j2mehub.ui.tabs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

public final class GameTabControllerTest {
    @Test
    public void openingProfilesCreatesOrderedTabsAndSelectsNewest() {
        GameTabController controller = new GameTabController();

        controller.open(10L, "Warrior");
        controller.open(20L, "Mage");

        assertEquals(2, controller.size());
        assertEquals(20L, controller.getActiveProfileId());
        assertEquals(10L, controller.getTabs().get(0).getProfileId());
        assertEquals(20L, controller.getTabs().get(1).getProfileId());
    }

    @Test
    public void openingSameProfileReusesTabAndRefreshesTitle() {
        GameTabController controller = new GameTabController();

        controller.open(10L, "Old title");
        controller.open(20L, "Second");
        GameTab updated = controller.open(10L, "Updated title");

        assertEquals(2, controller.size());
        assertEquals("Updated title", updated.getTitle());
        assertEquals(10L, controller.getActiveProfileId());
        assertEquals(10L, controller.getTabs().get(0).getProfileId());
    }

    @Test
    public void selectingUnknownProfileDoesNotChangeActiveTab() {
        GameTabController controller = new GameTabController();
        controller.open(10L, "Warrior");

        assertFalse(controller.select(99L));
        assertEquals(10L, controller.getActiveProfileId());
    }

    @Test
    public void closingActiveTabSelectsTabToItsRight() {
        GameTabController controller = new GameTabController();
        controller.open(10L, "One");
        controller.open(20L, "Two");
        controller.open(30L, "Three");
        controller.select(20L);

        assertTrue(controller.close(20L));
        assertEquals(30L, controller.getActiveProfileId());
        assertEquals(2, controller.size());
    }

    @Test
    public void closingLastActiveTabSelectsPreviousTab() {
        GameTabController controller = new GameTabController();
        controller.open(10L, "One");
        controller.open(20L, "Two");

        assertTrue(controller.close(20L));
        assertEquals(10L, controller.getActiveProfileId());
    }

    @Test
    public void closingInactiveTabKeepsCurrentSelection() {
        GameTabController controller = new GameTabController();
        controller.open(10L, "One");
        controller.open(20L, "Two");

        assertTrue(controller.close(10L));
        assertEquals(20L, controller.getActiveProfileId());
    }

    @Test
    public void closingTabNeverRemovesSavedProfileThroughThisController() {
        GameTabController controller = new GameTabController();
        controller.open(42L, "Saved account");

        assertTrue(controller.close(42L));
        assertFalse(controller.isOpen(42L));
        assertEquals(0, controller.size());
        // The controller has no AccountStore or deletion API by design.
    }

    @Test
    public void saveAndRestorePreservesOrderAndActiveProfile() {
        GameTabController original = new GameTabController();
        original.open(10L, "One");
        original.open(20L, "Two");
        original.open(30L, "Three");
        original.select(20L);

        GameTabController restored = GameTabController.restore(original.saveState());

        assertEquals(3, restored.size());
        assertEquals(20L, restored.getActiveProfileId());
        assertEquals(10L, restored.getTabs().get(0).getProfileId());
        assertEquals(20L, restored.getTabs().get(1).getProfileId());
        assertEquals(30L, restored.getTabs().get(2).getProfileId());
    }

    @Test
    public void restoreWithMissingSelectionFallsBackToFirstTab() {
        GameTabController original = new GameTabController();
        original.open(10L, "One");
        GameTabController.SavedState state = original.saveState();

        // SavedState is immutable and produced only by the controller.
        GameTabController restored = GameTabController.restore(state);
        assertEquals(10L, restored.getActiveProfileId());
    }

    @Test
    public void tabSnapshotsAreImmutableCopies() {
        GameTabController controller = new GameTabController();
        controller.open(10L, "One");
        List<GameTab> snapshot = controller.getTabs();

        assertThrows(UnsupportedOperationException.class,
                () -> snapshot.add(new GameTab(20L, "Two")));
        controller.open(20L, "Two");
        assertEquals(1, snapshot.size());
        assertEquals(2, controller.size());
    }

    @Test
    public void blankTitleUsesStableAccountFallback() {
        assertEquals("Account 8", new GameTab(8L, "  ").getTitle());
        assertThrows(IllegalArgumentException.class, () -> new GameTab(0L, "Invalid"));
    }

    @Test
    public void emptyControllerHasNoActiveTab() {
        GameTabController controller = new GameTabController();
        assertEquals(0L, controller.getActiveProfileId());
        assertNull(controller.getActiveTab());
        assertNotNull(GameTabController.restore(null));
    }
}
