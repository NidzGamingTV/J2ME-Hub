package com.trg.j2mehub.runtime;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.trg.j2mehub.MainActivity;

public final class ScheduledLaunchReceiver extends BroadcastReceiver {
    private static final String CHANNEL_ID = "scheduled_game_launch";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !"com.trg.j2mehub.SCHEDULED_LAUNCH".equals(intent.getAction())) return;
        long profileId = intent.getLongExtra(SessionSurfaceProtocol.EXTRA_PROFILE_ID, 0L);
        if (profileId <= 0L) return;
        ScheduledLaunchScheduler.cancel(context, profileId);
        String profileName = intent.getStringExtra("com.trg.j2mehub.SCHEDULED_PROFILE_NAME");
        NotificationManager manager = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                manager.createNotificationChannel(new NotificationChannel(CHANNEL_ID,
                        "Scheduled game reminders", NotificationManager.IMPORTANCE_DEFAULT));
            }
            Intent openHub = new Intent(context, MainActivity.class)
                    .setAction("com.trg.j2mehub.OPEN_SCHEDULED_PROFILE")
                    .setData(Uri.parse("j2mehub://open/" + profileId))
                    .putExtra("com.trg.j2mehub.SCHEDULED_PROFILE_ID", profileId)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            PendingIntent content = PendingIntent.getActivity(context,
                    (int) (profileId ^ (profileId >>> 32)), openHub,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            NotificationCompat.Builder notification = new NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_media_play)
                    .setContentTitle("J2ME Hub · Scheduled game")
                    .setContentText("Ready to open " + (profileName == null ? "your game" : profileName))
                    .setContentIntent(content)
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT);
            manager.notify((int) (profileId ^ (profileId >>> 32)), notification.build());
        } catch (SecurityException ignored) {
            // Notification permission may be disabled; no background Activity launch is attempted.
        }
    }
}
