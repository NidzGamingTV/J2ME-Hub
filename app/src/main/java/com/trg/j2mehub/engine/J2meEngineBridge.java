package com.trg.j2mehub.engine;

/**
 * Runtime boundary owned by J2ME Hub. A concrete emulator adapter is intentionally
 * unavailable until per-account runtime isolation has been audited and tested.
 */
public interface J2meEngineBridge {
    boolean isAvailable();
    String getStatusMessage();
}
