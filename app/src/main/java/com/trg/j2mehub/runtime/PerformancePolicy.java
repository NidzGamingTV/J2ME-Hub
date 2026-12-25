package com.trg.j2mehub.runtime;

/** Pure policy so session limits can be tested without an Android device. */
public final class PerformancePolicy {
    public static final int MAX_CONFIGURED_SESSIONS = 6;

    private PerformancePolicy() {}

    public static int recommendedSessionLimit(DevicePerformanceProfile device) {
        if (device == null) return 1;
        long total = device.getTotalRamMb();
        long available = device.getAvailableRamMb();

        int limit;
        if (device.lowRamDevice || total < 3072L || device.appHeapLimitMb < 192) {
            limit = 1;
        } else if (total < 4608L || device.processorCount <= 4) {
            limit = 2;
        } else if (total < 6144L) {
            limit = 3;
        } else if (total < 8192L) {
            limit = 4;
        } else {
            limit = MAX_CONFIGURED_SESSIONS;
        }

        if (available < 384L) return 1;
        if (available < 640L) limit = Math.min(limit, 2);
        else if (available < 896L) limit = Math.min(limit, 3);

        if (device.powerSaveMode) limit = Math.min(limit, 2);
        if (device.thermalStatus >= 4) return 1;
        if (device.thermalStatus >= 3) limit = Math.min(limit, 2);
        return Math.max(1, Math.min(MAX_CONFIGURED_SESSIONS, limit));
    }

    public static int allowedSessionLimit(DevicePerformanceProfile device, PerformanceMode mode,
                                          int manualLimit) {
        int hardwareLimit = recommendedSessionLimit(device);
        if (mode == PerformanceMode.LITE) {
            hardwareLimit = Math.min(hardwareLimit, 1);
        }
        if (manualLimit > 0) {
            hardwareLimit = Math.min(hardwareLimit, manualLimit);
        }
        return Math.max(1, Math.min(MAX_CONFIGURED_SESSIONS, hardwareLimit));
    }

    public static int targetFps(PerformanceMode mode) {
        if (mode == PerformanceMode.LITE) return 15;
        if (mode == PerformanceMode.PERFORMANCE) return 30;
        return 20;
    }

    public static float renderScale(PerformanceMode mode) {
        if (mode == PerformanceMode.LITE) return 0.75f;
        if (mode == PerformanceMode.PERFORMANCE) return 1.0f;
        return 0.85f;
    }

    public static boolean shouldThrottleBackground(PerformanceMode mode) {
        return mode != PerformanceMode.PERFORMANCE;
    }
}
