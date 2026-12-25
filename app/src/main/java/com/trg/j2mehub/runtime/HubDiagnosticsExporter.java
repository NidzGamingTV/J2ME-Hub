package com.trg.j2mehub.runtime;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Build;

import com.trg.j2mehub.data.AccountProfile;
import com.trg.j2mehub.data.AccountStore;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Exports a privacy-conscious device/runtime report; it does not collect logcat or game data. */
public final class HubDiagnosticsExporter {
    private HubDiagnosticsExporter() {}

    public static void write(Context context, AccountStore store,
                             SessionProcessManager sessions,
                             PerformanceSettingsStore preferences,
                             OutputStream output) throws IOException {
        if (context == null || store == null || sessions == null
                || preferences == null || output == null) {
            throw new IllegalArgumentException("Diagnostics dependencies are required.");
        }

        DevicePerformanceProfile device = new DevicePerformanceMonitor(context).snapshot();
        StringBuilder report = new StringBuilder(4096);
        report.append("J2ME HUB DIAGNOSTICS\n");
        report.append("Generated epoch ms: ").append(System.currentTimeMillis()).append('\n');
        report.append("Package: ").append(context.getPackageName()).append('\n');
        report.append("Android: ").append(Build.VERSION.RELEASE)
                .append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        report.append("Device: ").append(Build.MANUFACTURER).append(' ')
                .append(Build.MODEL).append('\n');
        report.append("Total RAM MB: ").append(device.getTotalRamMb()).append('\n');
        report.append("Available RAM MB: ").append(device.getAvailableRamMb()).append('\n');
        report.append("CPU cores: ").append(device.processorCount).append('\n');
        report.append("Low RAM device: ").append(device.lowRamDevice).append('\n');
        report.append("Battery saver: ").append(device.powerSaveMode).append('\n');
        report.append("Thermal status: ").append(device.thermalStatus).append('\n');
        report.append("Battery saver: ").append(device.powerSaveMode).append('\n');
        report.append("Thermal status: ").append(device.thermalStatus).append('\n');
        report.append("App heap limit MB: ").append(device.appHeapLimitMb).append('\n');
        report.append("Performance mode: ").append(preferences.getMode()).append('\n');
        report.append("Manual session cap: ").append(preferences.getManualSessionLimit()).append('\n');
        report.append("Reserved worker sessions: ").append(sessions.getReservedSessionCount()).append('\n');
        report.append("Available worker slots: ").append(sessions.getAvailableSessionSlots()).append('\n');

        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            report.append("App version: ").append(info.versionName).append(" (")
                    .append(info.versionCode).append(")\n");
        } catch (Exception ignored) {
            report.append("App version: unavailable\n");
        }

        List<AccountProfile> profiles = store.getAll();
        report.append("Saved profiles: ").append(profiles.size()).append('\n');
        for (AccountProfile profile : profiles) {
            SessionLanePool.Lane lane = sessions.findLane(profile.id);
            boolean running = lane != null && sessions.isProcessAlive(lane);
            long uptime = running ? sessions.getAssignedDurationMillis(lane, profile.id) : 0L;
            SessionHealthStore health = new SessionHealthStore(context);
            report.append("Profile ").append(profile.id)
                    .append(": ").append(safe(profile.displayName))
                    .append(" | game=").append(safe(profile.gameTitle))
                    .append(" | jar=").append(profile.hasPrivateJarCopy() ? "private-copy" : "not-imported")
                    .append(" | session=").append(running ? lane.name() : "not-running")
                    .append(" | uptime_ms=").append(uptime)
                    .append(" | crashes=").append(health.getCrashCount(profile.id))
                    .append(" | recoveries=").append(health.getRecoveryCount(profile.id))
                    .append('\n');
        }

        byte[] bytes = report.toString().getBytes(StandardCharsets.UTF_8);
        output.write(bytes);
        output.flush();
    }

    private static String safe(String value) {
        if (value == null) return "";
        return value.replace('\n', ' ').replace('\r', ' ');
    }
}
