package com.trg.j2mehub.runtime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable, bounded macro event list for a single J2ME account. */
public final class MacroSequence {
    public static final int MAX_EVENTS = 500;
    private final List<MacroEvent> events;

    public MacroSequence(List<MacroEvent> events) {
        if (events == null || events.size() > MAX_EVENTS) {
            throw new IllegalArgumentException("A macro may contain at most 500 key events.");
        }
        ArrayList<MacroEvent> copy = new ArrayList<>(events);
        long previous = -1L;
        for (MacroEvent event : copy) {
            if (event == null || event.eventOffsetMs < previous) {
                throw new IllegalArgumentException("Macro events must be ordered by event time.");
            }
            previous = event.eventOffsetMs;
        }
        this.events = Collections.unmodifiableList(copy);
    }

    public List<MacroEvent> getEvents() {
        return events;
    }

    public int size() {
        return events.size();
    }

    public String encode() {
        StringBuilder output = new StringBuilder();
        for (MacroEvent event : events) {
            if (output.length() > 0) output.append(';');
            output.append(event.encode());
        }
        return output.toString();
    }

    public static MacroSequence decode(String encoded) {
        ArrayList<MacroEvent> events = new ArrayList<>();
        if (encoded == null || encoded.trim().isEmpty()) return new MacroSequence(events);
        String[] parts = encoded.split(";", -1);
        if (parts.length > MAX_EVENTS) throw new IllegalArgumentException("Macro event limit exceeded.");
        for (String part : parts) {
            if (!part.trim().isEmpty()) events.add(MacroEvent.decode(part));
        }
        return new MacroSequence(events);
    }
}
