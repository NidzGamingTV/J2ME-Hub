package javax.microedition.shell;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Message;
import android.os.Messenger;
import android.view.SurfaceControlViewHost;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.WindowManager;

import com.trg.j2mehub.runtime.SessionSurfaceProtocol;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/** Creates a remote view hierarchy that the Hub embeds into its own SurfaceView. */
public final class HubSurfaceHost {
    private static final Map<Activity, SurfaceControlViewHost> HOSTS =
            Collections.synchronizedMap(new WeakHashMap<>());

    private HubSurfaceHost() {}

    public static boolean attach(Activity activity, View root) {
        Intent intent = activity.getIntent();
        Bundle surfaceData = intent.getBundleExtra(SessionSurfaceProtocol.EXTRA_SURFACE_DATA);
        IBinder hostToken = surfaceData == null ? null
                : surfaceData.getBinder(SessionSurfaceProtocol.EXTRA_HOST_TOKEN);
        Messenger callback = intent.getParcelableExtra(SessionSurfaceProtocol.EXTRA_CALLBACK);
        if (hostToken == null || callback == null) return true;

        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                throw new IllegalStateException("Embedded sessions require Android 11 or newer.");
            }
            release(activity);
            ViewParent parent = root.getParent();
            if (parent instanceof ViewGroup) ((ViewGroup) parent).removeView(root);

            int width = intent.getIntExtra(SessionSurfaceProtocol.EXTRA_WIDTH, 0);
            int height = intent.getIntExtra(SessionSurfaceProtocol.EXTRA_HEIGHT, 0);
            if (width <= 0 || height <= 0) {
                throw new IllegalStateException("Hub game surface has no measured size.");
            }

            SurfaceControlViewHost host =
                    new SurfaceControlViewHost(activity, activity.getDisplay(), hostToken);
            host.setView(root, width, height);
            HOSTS.put(activity, host);

            activity.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            activity.getWindow().getDecorView().setBackgroundColor(Color.TRANSPARENT);
            // Touch input is handled by the Hub's embedded SurfaceView; keep
            // the worker Activity focusable so hardware/key events still reach
            // MicroActivity.dispatchKeyEvent().
            activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);

            SurfaceControlViewHost.SurfacePackage surfacePackage = host.getSurfacePackage();
            if (surfacePackage == null) {
                throw new IllegalStateException("Android did not return an embedded session surface.");
            }
            Bundle data = new Bundle();
            data.putLong(SessionSurfaceProtocol.EXTRA_PROFILE_ID,
                    intent.getLongExtra(SessionSurfaceProtocol.EXTRA_PROFILE_ID, 0L));
            data.putParcelable(SessionSurfaceProtocol.EXTRA_SURFACE_PACKAGE, surfacePackage);
            Message ready = Message.obtain(null, SessionSurfaceProtocol.MSG_SURFACE_READY);
            ready.setData(data);
            callback.send(ready);
            return true;
        } catch (Exception error) {
            try {
                Bundle data = new Bundle();
                data.putLong(SessionSurfaceProtocol.EXTRA_PROFILE_ID,
                        intent.getLongExtra(SessionSurfaceProtocol.EXTRA_PROFILE_ID, 0L));
                data.putString("error", error.getMessage() == null
                        ? error.toString() : error.getMessage());
                Message failed = Message.obtain(null, SessionSurfaceProtocol.MSG_SURFACE_FAILED);
                failed.setData(data);
                callback.send(failed);
            } catch (Exception ignored) {
                // The Hub may have been destroyed while this worker was attaching.
            }
            release(activity);
            return false;
        }
    }

    public static void resize(Activity activity, int width, int height) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R
                || activity == null || width <= 0 || height <= 0) return;
        SurfaceControlViewHost host = HOSTS.get(activity);
        if (host != null) host.relayout(width, height);
    }

    public static void release(Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return;
        SurfaceControlViewHost host = HOSTS.remove(activity);
        if (host != null) host.release();
    }
}
