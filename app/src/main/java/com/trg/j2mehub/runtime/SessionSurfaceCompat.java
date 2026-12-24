package com.trg.j2mehub.runtime;

import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.view.SurfaceControlViewHost;
import android.view.SurfaceView;

import androidx.annotation.RequiresApi;

/** API 30 bridge kept separate so older Android versions never load SurfaceControl classes. */
@RequiresApi(api = Build.VERSION_CODES.R)
public final class SessionSurfaceCompat {
    private SessionSurfaceCompat() {}

    public static IBinder getHostToken(SurfaceView view) {
        return view.getHostToken();
    }

    public static void mount(SurfaceView view, Object surfacePackage) {
        if (!(surfacePackage instanceof SurfaceControlViewHost.SurfacePackage)) {
            throw new IllegalArgumentException("A valid SurfacePackage is required.");
        }
        view.setChildSurfacePackage((SurfaceControlViewHost.SurfacePackage) surfacePackage);
    }

    @SuppressWarnings("deprecation")
    public static Object readSurfacePackage(Bundle data) {
        data.setClassLoader(SurfaceControlViewHost.SurfacePackage.class.getClassLoader());
        return data.getParcelable(SessionSurfaceProtocol.EXTRA_SURFACE_PACKAGE);
    }

    public static void release(Object surfacePackage) {
        if (surfacePackage instanceof SurfaceControlViewHost.SurfacePackage) {
            ((SurfaceControlViewHost.SurfacePackage) surfacePackage).release();
        }
    }
}
