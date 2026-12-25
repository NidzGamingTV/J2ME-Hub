package com.trg.j2mehub.runtime;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;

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
        return new DevicePerformanceProfile(memory.totalMem, memory.availMem,
                Runtime.getRuntime().availableProcessors(), heapMb, lowRam);
    }
}
