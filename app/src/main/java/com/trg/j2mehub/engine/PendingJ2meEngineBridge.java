package com.trg.j2mehub.engine;

public final class PendingJ2meEngineBridge implements J2meEngineBridge {
    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public String getStatusMessage() {
        return "Emulator engine integration is pending. Game launch and live sessions are not enabled in this trial.";
    }
}
