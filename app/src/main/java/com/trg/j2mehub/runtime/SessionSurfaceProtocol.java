package com.trg.j2mehub.runtime;

/** IPC contract for embedding isolated J2ME worker views inside the Hub SurfaceView. */
public final class SessionSurfaceProtocol {
    private SessionSurfaceProtocol() {}

    public static final String EXTRA_PROFILE_ID = "com.trg.j2mehub.PROFILE_ID";
    public static final String EXTRA_HOST_TOKEN = "com.trg.j2mehub.surface.HOST_TOKEN";
    public static final String EXTRA_SURFACE_DATA = "com.trg.j2mehub.surface.DATA";
    public static final String EXTRA_CALLBACK = "com.trg.j2mehub.surface.CALLBACK";
    public static final String EXTRA_WIDTH = "com.trg.j2mehub.surface.WIDTH";
    public static final String EXTRA_HEIGHT = "com.trg.j2mehub.surface.HEIGHT";
    public static final String EXTRA_SURFACE_PACKAGE = "com.trg.j2mehub.surface.PACKAGE";
    public static final String ACTION_CLOSE_SESSION = "com.trg.j2mehub.surface.CLOSE_SESSION";
    public static final String ACTION_RESIZE_SESSION = "com.trg.j2mehub.surface.RESIZE_SESSION";
    public static final String ACTION_PAUSE_SESSION = "com.trg.j2mehub.surface.PAUSE_SESSION";
    public static final String ACTION_RESUME_SESSION = "com.trg.j2mehub.surface.RESUME_SESSION";
    public static final String ACTION_APPLY_SETTINGS = "com.trg.j2mehub.surface.APPLY_SETTINGS";
    public static final String EXTRA_TARGET_FPS = "com.trg.j2mehub.surface.TARGET_FPS";
    public static final String EXTRA_BACKGROUND = "com.trg.j2mehub.surface.BACKGROUND";
    public static final String EXTRA_SETTINGS_REVISION = "com.trg.j2mehub.surface.SETTINGS_REVISION";
    public static final String EXTRA_RENDER_SCALE = "com.trg.j2mehub.surface.RENDER_SCALE";
    public static final String EXTRA_KEEP_SCREEN_ON = "com.trg.j2mehub.surface.KEEP_SCREEN_ON";
    public static final String EXTRA_BUTTON_OPACITY = "com.trg.j2mehub.surface.BUTTON_OPACITY";
    public static final String EXTRA_ORIENTATION = "com.trg.j2mehub.surface.ORIENTATION";
    public static final String EXTRA_KEYMAP = "com.trg.j2mehub.surface.KEYMAP";

    public static final int MSG_SURFACE_READY = 7101;
    public static final int MSG_SURFACE_FAILED = 7102;
}
