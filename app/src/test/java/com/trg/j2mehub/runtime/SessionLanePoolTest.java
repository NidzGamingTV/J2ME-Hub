package com.trg.j2mehub.runtime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class SessionLanePoolTest {
    @Test
    public void reservesTwoDifferentProfilesInSeparateLanes() {
        SessionLanePool pool = new SessionLanePool();
        SessionLanePool.Lane first = pool.acquire(101L);
        SessionLanePool.Lane second = pool.acquire(202L);

        assertTrue(first != second);
        assertEquals(first, pool.findLane(101L));
        assertEquals(second, pool.findLane(202L));
        assertEquals(2, pool.getReservedCount());
    }

    @Test
    public void reacquiringSameProfileDoesNotConsumeAnotherLane() {
        SessionLanePool pool = new SessionLanePool();
        SessionLanePool.Lane first = pool.acquire(101L);

        assertEquals(first, pool.acquire(101L));
        assertEquals(1, pool.getReservedCount());
    }

    @Test
    public void rejectsThirdProfileUntilALaneIsReleased() {
        SessionLanePool pool = new SessionLanePool();
        pool.acquire(101L);
        pool.acquire(202L);

        assertThrows(IllegalStateException.class, () -> pool.acquire(303L));
        assertTrue(pool.release(SessionLanePool.Lane.PRIMARY, 101L));
        assertEquals(SessionLanePool.Lane.PRIMARY, pool.acquire(303L));
    }

    @Test
    public void cannotReleaseAnotherProfilesLane() {
        SessionLanePool pool = new SessionLanePool();
        SessionLanePool.Lane lane = pool.acquire(101L);

        assertFalse(pool.release(lane, 202L));
        assertEquals(lane, pool.findLane(101L));
        assertNull(pool.findLane(202L));
    }
}
