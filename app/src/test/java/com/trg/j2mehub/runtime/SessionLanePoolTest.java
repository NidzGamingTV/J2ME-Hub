package com.trg.j2mehub.runtime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class SessionLanePoolTest {
    @Test
    public void reservesSixDifferentProfilesInSixSeparateWorkerLanes() {
        SessionLanePool pool = new SessionLanePool();
        SessionLanePool.Lane[] lanes = SessionLanePool.Lane.values();

        for (int i = 0; i < lanes.length; i++) {
            assertEquals(lanes[i], pool.acquire(101L + i));
            assertEquals(lanes[i], pool.findLane(101L + i));
        }

        assertEquals(6, pool.getCapacity());
        assertEquals(6, pool.getReservedCount());
    }

    @Test
    public void reacquiringSameProfileDoesNotConsumeAnotherLane() {
        SessionLanePool pool = new SessionLanePool();
        SessionLanePool.Lane first = pool.acquire(101L);

        assertEquals(first, pool.acquire(101L));
        assertEquals(1, pool.getReservedCount());
    }

    @Test
    public void rejectsSeventhProfileUntilALaneIsReleased() {
        SessionLanePool pool = new SessionLanePool();
        for (int i = 0; i < 6; i++) pool.acquire(101L + i);

        assertThrows(IllegalStateException.class, () -> pool.acquire(707L));
        assertTrue(pool.release(SessionLanePool.Lane.PRIMARY, 101L));
        assertEquals(SessionLanePool.Lane.PRIMARY, pool.acquire(707L));
        assertEquals(6, pool.getReservedCount());
    }

    @Test
    public void cannotReleaseAnotherProfilesLane() {
        SessionLanePool pool = new SessionLanePool();
        SessionLanePool.Lane lane = pool.acquire(101L);

        assertFalse(pool.release(lane, 202L));
        assertEquals(lane, pool.findLane(101L));
        assertNull(pool.findLane(202L));
    }

    @Test
    public void everyLaneHasAnIsolatedProcessAndDistinctWorkerActivity() {
        java.util.HashSet<String> processes = new java.util.HashSet<>();
        java.util.HashSet<String> activities = new java.util.HashSet<>();
        for (SessionLanePool.Lane lane : SessionLanePool.Lane.values()) {
            assertTrue(processes.add(lane.getProcessSuffix()));
            assertTrue(activities.add(lane.getWorkerActivityClassName()));
        }
        assertEquals(6, processes.size());
        assertEquals(6, activities.size());
    }

    @Test
    public void eachLaneMapsToItsExpectedAndroidWorkerProcessAndActivity() {
        assertEquals(":hub_session_one", SessionLanePool.Lane.PRIMARY.getProcessSuffix());
        assertEquals("javax.microedition.shell.SessionOneActivity",
                SessionLanePool.Lane.PRIMARY.getWorkerActivityClassName());
        assertEquals(":hub_session_two", SessionLanePool.Lane.SECONDARY.getProcessSuffix());
        assertEquals("javax.microedition.shell.SessionTwoActivity",
                SessionLanePool.Lane.SECONDARY.getWorkerActivityClassName());
        assertEquals(":hub_session_three", SessionLanePool.Lane.TERTIARY.getProcessSuffix());
        assertEquals("javax.microedition.shell.SessionThreeActivity",
                SessionLanePool.Lane.TERTIARY.getWorkerActivityClassName());
        assertEquals(":hub_session_four", SessionLanePool.Lane.QUATERNARY.getProcessSuffix());
        assertEquals("javax.microedition.shell.SessionFourActivity",
                SessionLanePool.Lane.QUATERNARY.getWorkerActivityClassName());
        assertEquals(":hub_session_five", SessionLanePool.Lane.QUINARY.getProcessSuffix());
        assertEquals("javax.microedition.shell.SessionFiveActivity",
                SessionLanePool.Lane.QUINARY.getWorkerActivityClassName());
        assertEquals(":hub_session_six", SessionLanePool.Lane.SENARY.getProcessSuffix());
        assertEquals("javax.microedition.shell.SessionSixActivity",
                SessionLanePool.Lane.SENARY.getWorkerActivityClassName());
    }
}
