package com.trg.j2mehub.runtime;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import java.util.Calendar;

/** Schedules a user-visible reminder; Android still requires a tap to launch a game. */
public final class ScheduledLaunchScheduler {
    private ScheduledLaunchScheduler() {}

    public static void schedule(Context context, long profileId, String displayName,
                                long triggerAtMillis) {
        if (context == null || profileId <= 0L) {
            throw new IllegalArgumentException("Context and profile ID are required.");
        }
        if (triggerAtMillis <= System.currentTimeMillis()) {
            throw new IllegalArgumentException("Choose a future date and time.");
        }
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null) throw new IllegalStateException("Alarm scheduling is unavailable.");
        Intent intent = new Intent(context, ScheduledLaunchReceiver.class)
                .setAction("com.trg.j2mehub.SCHEDULED_LAUNCH")
                .setData(Uri.parse("j2mehub://scheduled/" + profileId))
                .putExtra(SessionSurfaceProtocol.EXTRA_PROFILE_ID, profileId)
                .putExtra("com.trg.j2mehub.SCHEDULED_PROFILE_NAME",
                        displayName == null ? "Game profile" : displayName);
        PendingIntent pending = PendingIntent.getBroadcast(context,
                requestCode(profileId), intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending);
    }

    public static boolean isScheduled(Context context, long profileId) {
        if (context == null || profileId <= 0L) return false;
        Intent intent = new Intent(context, ScheduledLaunchReceiver.class)
                .setAction("com.trg.j2mehub.SCHEDULED_LAUNCH")
                .setData(Uri.parse("j2mehub://scheduled/" + profileId));
        PendingIntent pending = PendingIntent.getBroadcast(context, requestCode(profileId),
                intent, PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        return pending != null;
    }

    public static void cancel(Context context, long profileId) {
        if (context == null || profileId <= 0L) return;
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, ScheduledLaunchReceiver.class)
                .setAction("com.trg.j2mehub.SCHEDULED_LAUNCH")
                .setData(Uri.parse("j2mehub://scheduled/" + profileId));
        PendingIntent pending = PendingIntent.getBroadcast(context, requestCode(profileId),
                intent, PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pending != null) {
            if (alarms != null) alarms.cancel(pending);
            pending.cancel();
        }
    }

    private static int requestCode(long profileId) {
        return (int) (profileId ^ (profileId >>> 32));
    }
}
