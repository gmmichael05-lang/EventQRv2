package com.eventqr.integration;

/** Provided by the extension. Without it every event is attendance only. */
public interface MilestoneModeReader {
    boolean milestonesEnabled(Long eventId);
}
