package com.trg.j2mehub.runtime;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;
import android.os.PowerManager;

/** Reads current device memory without polling or starting a background service. */
public final class DevicePerformanceMonitor {
    private final Context appContext;

    public DevicePerformanceMonitor(Context context) {
        if (context == null) throw new IllegalArgumentException("Context is required.");
        appContext = context.getApplicationContext();
    }

    public DevicePerformanceProfile snapshot() {
        ActivityManager manager = (ActivityManager) appContext.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
        if (manager != null) manager.getMemoryInfo(memory);
        boolean lowRam = Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT
                && manager != null && manager.isLowRamDevice();
        int heapMb = manager == null ? 128 : manager.getMemoryClass();
        PowerManager power = (PowerManager) appContext.getSystemService(Context.POWER_SERVICE);
        boolean powerSave = power != null && power.isPowerSaveMode();
        int thermalStatus = 0;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && power != null) {
            thermalStatus = power.getCurrentThermalStatus();
        }
        return new DevicePerformanceProfile(memory.totalMem, memory.availMem,
                Runtime.getRuntime().availableProcessors(), heapMb, lowRam,
                powerSave, thermalStatus);
    }
}
