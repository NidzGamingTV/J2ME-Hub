package javax.microedition.shell;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

/**
 * Raises the importance of one user-started J2ME worker process while its
 * game is backgrounded. Android can still stop the process; this is not a
 * guarantee against low-memory or vendor battery-management termination.
 */
public class HubSessionKeepAliveService extends Service {
    public static final String EXTRA_PROFILE_ID = "com.trg.j2mehub.keepalive.PROFILE_ID";
    public static final String EXTRA_PROFILE_NAME = "com.trg.j2mehub.keepalive.PROFILE_NAME";
    private static final String CHANNEL_ID = "j2mehub_active_sessions";

    public static boolean start(Context context, Class<? extends Service> serviceClass,
                                long profileId, String profileName) {
        if (context == null || serviceClass == null || profileId <= 0L) return false;
        Intent intent = new Intent(context, serviceClass)
                .putExtra(EXTRA_PROFILE_ID, profileId)
                .putExtra(EXTRA_PROFILE_NAME, profileName == null ? "Game account" : profileName);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
            return true;
        } catch (RuntimeException error) {
            Log.e("J2MEHubKeepAlive", "Unable to start worker keep-alive service", error);
            return false;
        }
    }

    public static void stop(Context context, Class<? extends Service> serviceClass) {
        if (context == null || serviceClass == null) return;
        try {
            context.stopService(new Intent(context, serviceClass));
        } catch (RuntimeException error) {
            Log.w("J2MEHubKeepAlive", "Unable to stop worker keep-alive service", error);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || intent.getLongExtra(EXTRA_PROFILE_ID, 0L) <= 0L) {
            stopSelf(startId);
            return START_NOT_STICKY;
        }
        long profileId = intent.getLongExtra(EXTRA_PROFILE_ID, 0L);
        String profileName = intent.getStringExtra(EXTRA_PROFILE_NAME);
        if (profileName == null || profileName.trim().isEmpty()) profileName = "Game account";

        int notificationId = 0x4A320000 | (getClass().getName().hashCode() & 0x0000FFFF);
        if (notificationId == 0) notificationId = 0x4A320001;
        Intent openHub = new Intent(this, com.trg.j2mehub.MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra("com.trg.j2mehub.OPEN_PROFILE_ID", profileId);
        int pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) pendingFlags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent contentIntent = PendingIntent.getActivity(
                this, notificationId, openHub, pendingFlags);

        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        Notification notification = builder
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle(profileName + " is running")
                .setContentText("Game session stays active while you use another tab")
                .setCategory(Notification.CATEGORY_SERVICE)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setGroup(CHANNEL_ID)
                .setContentIntent(contentIntent)
                .build();
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(notificationId, notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(notificationId, notification);
            }
        } catch (RuntimeException error) {
            Log.e("J2MEHubKeepAlive", "Unable to promote worker to foreground service", error);
            stopSelf(startId);
            return START_NOT_STICKY;
        }
        return START_NOT_STICKY;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager == null || manager.getNotificationChannel(CHANNEL_ID) != null) return;
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "Active game sessions", NotificationManager.IMPORTANCE_LOW);
        channel.setDescription("Shows game accounts that are running in background tabs.");
        manager.createNotificationChannel(channel);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
