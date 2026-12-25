package com.trg.j2mehub.runtime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Test;

public final class MacroSequenceTest {
    @Test
    public void macroRoundTripsOrderedKeyDownAndKeyUpEvents() {
        MacroSequence original = new MacroSequence(Arrays.asList(
                new MacroEvent(29, 0, 0L, 0L),
                new MacroEvent(29, 1, 0L, 120L),
                new MacroEvent(22, 0, 340L, 340L),
                new MacroEvent(22, 1, 340L, 420L)));

        MacroSequence restored = MacroSequence.decode(original.encode());

        assertEquals(4, restored.size());
        assertEquals(original.encode(), restored.encode());
        assertEquals(22, restored.getEvents().get(2).keyCode);
    }

    @Test
    public void rejectsOutOfOrderEventsAndOverlongMacros() {
        assertThrows(IllegalArgumentException.class, () -> new MacroSequence(Arrays.asList(
                new MacroEvent(29, 0, 0L, 100L),
                new MacroEvent(29, 1, 0L, 50L))));
        java.util.ArrayList<MacroEvent> many = new java.util.ArrayList<>();
        for (int i = 0; i <= MacroSequence.MAX_EVENTS; i++) {
            many.add(new MacroEvent(29, 0, i, i));
        }
        assertThrows(IllegalArgumentException.class, () -> new MacroSequence(many));
    }

    @Test
    public void malformedOrEmptyEncodingsAreHandledSafely() {
        assertEquals(0, MacroSequence.decode("").size());
        assertEquals(0, MacroSequence.decode(null).size());
        assertThrows(IllegalArgumentException.class,
                () -> MacroSequence.decode("29,0,0"));
    }
}
