package com.trg.j2mehub.runtime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class PerformancePolicyTest {
    private static DevicePerformanceProfile device(long totalMb, long availableMb,
                                                   int cores, int heapMb, boolean lowRam) {
        return new DevicePerformanceProfile(totalMb * 1024L * 1024L,
                availableMb * 1024L * 1024L, cores, heapMb, lowRam);
    }

    @Test
    public void lowRamDevicesReceiveSingleSessionBudget() {
        assertEquals(1, PerformancePolicy.recommendedSessionLimit(
                device(8192, 4096, 8, 256, true)));
        assertEquals(1, PerformancePolicy.recommendedSessionLimit(
                device(2048, 1500, 8, 256, false)));
    }

    @Test
    public void availableMemoryReducesTheHardwareBudget() {
        assertEquals(1, PerformancePolicy.recommendedSessionLimit(device(8192, 300, 8, 512, false)));
        assertEquals(2, PerformancePolicy.recommendedSessionLimit(device(8192, 500, 8, 512, false)));
        assertEquals(3, PerformancePolicy.recommendedSessionLimit(device(8192, 800, 8, 512, false)));
        assertEquals(6, PerformancePolicy.recommendedSessionLimit(device(12288, 4096, 8, 512, false)));
    }

    @Test
    public void manualCapCanOnlyReduceHardwareBudget() {
        DevicePerformanceProfile profile = device(12288, 4096, 8, 512, false);
        assertEquals(3, PerformancePolicy.allowedSessionLimit(
                profile, PerformanceMode.PERFORMANCE, 3));
        assertEquals(6, PerformancePolicy.allowedSessionLimit(
                profile, PerformanceMode.PERFORMANCE, 0));
        assertEquals(1, PerformancePolicy.allowedSessionLimit(
                profile, PerformanceMode.LITE, 0));
    }

    @Test
    public void batterySaverAndThermalPressureReduceTheSessionBudget() {
        DevicePerformanceProfile highEnd = new DevicePerformanceProfile(
                12L * 1024L * 1024L * 1024L,
                4L * 1024L * 1024L * 1024L,
                8, 512, false, true, 0);
        assertEquals(2, PerformancePolicy.recommendedSessionLimit(highEnd));

        DevicePerformanceProfile warm = new DevicePerformanceProfile(
                12L * 1024L * 1024L * 1024L,
                4L * 1024L * 1024L * 1024L,
                8, 512, false, false, 3);
        assertEquals(2, PerformancePolicy.recommendedSessionLimit(warm));

        DevicePerformanceProfile severe = new DevicePerformanceProfile(
                12L * 1024L * 1024L * 1024L,
                4L * 1024L * 1024L * 1024L,
                8, 512, false, false, 4);
        assertEquals(1, PerformancePolicy.recommendedSessionLimit(severe));
    }

    @Test
    public void presetsExposeExpectedRenderBudgets() {
        assertEquals(15, PerformancePolicy.targetFps(PerformanceMode.LITE));
        assertEquals(20, PerformancePolicy.targetFps(PerformanceMode.BALANCED));
        assertEquals(30, PerformancePolicy.targetFps(PerformanceMode.PERFORMANCE));
        assertTrue(PerformancePolicy.renderScale(PerformanceMode.LITE) < 1.0f);
        assertEquals(1.0f, PerformancePolicy.renderScale(PerformanceMode.PERFORMANCE), 0.001f);
        assertTrue(PerformancePolicy.shouldThrottleBackground(PerformanceMode.BALANCED));
        assertFalse(PerformancePolicy.shouldThrottleBackground(PerformanceMode.PERFORMANCE));
    }
}
