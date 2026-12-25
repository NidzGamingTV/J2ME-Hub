package com.trg.j2mehub.runtime;

/** Immutable snapshot of hardware limits used for conservative session budgeting. */
public final class DevicePerformanceProfile {
    public final long totalRamBytes;
    public final long availableRamBytes;
    public final int processorCount;
    public final int appHeapLimitMb;
    public final boolean lowRamDevice;
    public final boolean powerSaveMode;
    public final int thermalStatus;

    public DevicePerformanceProfile(long totalRamBytes, long availableRamBytes,
                                    int processorCount, int appHeapLimitMb,
                                    boolean lowRamDevice) {
        this(totalRamBytes, availableRamBytes, processorCount, appHeapLimitMb,
                lowRamDevice, false, 0);
    }

    public DevicePerformanceProfile(long totalRamBytes, long availableRamBytes,
                                    int processorCount, int appHeapLimitMb,
                                    boolean lowRamDevice, boolean powerSaveMode,
                                    int thermalStatus) {
        this.totalRamBytes = Math.max(0L, totalRamBytes);
        this.availableRamBytes = Math.max(0L, availableRamBytes);
        this.processorCount = Math.max(1, processorCount);
        this.appHeapLimitMb = Math.max(16, appHeapLimitMb);
        this.lowRamDevice = lowRamDevice;
        this.powerSaveMode = powerSaveMode;
        this.thermalStatus = Math.max(0, thermalStatus);
    }

    public long getAvailableRamMb() {
        return availableRamBytes / (1024L * 1024L);
    }

    public long getTotalRamMb() {
        return totalRamBytes / (1024L * 1024L);
    }
}
