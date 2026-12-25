package com.trg.j2mehub.ui.tabs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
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
        GameTabController.SavedState state = new GameTabController.SavedState(
                Arrays.asList(new GameTab(10L, "One"), new GameTab(20L, "Two")), 99L);

        GameTabController restored = GameTabController.restore(state);
        assertEquals(10L, restored.getActiveProfileId());
        assertEquals(2, restored.size());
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

    @Test
    public void openingTabsDoesNotAutomaticallyMaximizeAnyGame() {
        GameTabController controller = new GameTabController();
        controller.open(10L, "One");
        controller.open(20L, "Two");

        assertFalse(controller.isMaximized());
        assertEquals(0L, controller.getMaximizedProfileId());
        assertEquals(20L, controller.getActiveProfileId());
    }

    @Test
    public void maximizingOneTabSelectsItAndMinimizingKeepsTheTabOpen() {
        GameTabController controller = new GameTabController();
        controller.open(10L, "One");
        controller.open(20L, "Two");

        assertTrue(controller.maximize(10L));
        assertEquals(10L, controller.getActiveProfileId());
        assertTrue(controller.isMaximized(10L));
        assertFalse(controller.isMaximized(20L));

        controller.minimize();
        assertFalse(controller.isMaximized());
        assertTrue(controller.isOpen(10L));
        assertTrue(controller.isOpen(20L));
        assertEquals(10L, controller.getActiveProfileId());
    }

    @Test
    public void cannotMaximizeAProfileThatIsNotAnOpenTab() {
        GameTabController controller = new GameTabController();
        controller.open(10L, "One");

        assertFalse(controller.maximize(99L));
        assertFalse(controller.isMaximized());
        assertEquals(10L, controller.getActiveProfileId());
    }

    @Test
    public void closingMaximizedTabReturnsToMinimizedHubState() {
        GameTabController controller = new GameTabController();
        controller.open(10L, "One");
        controller.open(20L, "Two");
        controller.maximize(20L);

        assertTrue(controller.close(20L));
        assertFalse(controller.isMaximized());
        assertEquals(10L, controller.getActiveProfileId());
    }

    @Test
    public void saveAndRestorePreservesMaximizedTabOnlyWhenItStillExists() {
        GameTabController original = new GameTabController();
        original.open(10L, "One");
        original.open(20L, "Two");
        original.maximize(10L);

        GameTabController restored = GameTabController.restore(original.saveState());
        assertEquals(10L, restored.getActiveProfileId());
        assertEquals(10L, restored.getMaximizedProfileId());
        assertTrue(restored.isMaximized(10L));

        GameTabController.SavedState stale = new GameTabController.SavedState(
                Arrays.asList(new GameTab(20L, "Two")), 20L, 10L);
        GameTabController restoredStale = GameTabController.restore(stale);
        assertFalse(restoredStale.isMaximized());
        assertEquals(20L, restoredStale.getActiveProfileId());
    }
}
