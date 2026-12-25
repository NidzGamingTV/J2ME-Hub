package com.trg.j2mehub.runtime;

/** Cross-process IPC contract for recording and playing profile-specific key macros. */
public final class SessionMacroProtocol {
    private SessionMacroProtocol() {}

    public static final String ACTION_START_RECORD = "com.trg.j2mehub.macro.START_RECORD";
    public static final String ACTION_STOP_RECORD = "com.trg.j2mehub.macro.STOP_RECORD";
    public static final String ACTION_PLAY = "com.trg.j2mehub.macro.PLAY";
    public static final String ACTION_STOP_PLAYBACK = "com.trg.j2mehub.macro.STOP_PLAYBACK";
    public static final String ACTION_KEY_CAPTURED = "com.trg.j2mehub.macro.KEY_CAPTURED";

    public static final String EXTRA_PROFILE_ID = "com.trg.j2mehub.macro.PROFILE_ID";
    public static final String EXTRA_GENERATION = "com.trg.j2mehub.macro.GENERATION";
    public static final String EXTRA_NAME = "com.trg.j2mehub.macro.NAME";
    public static final String EXTRA_SEQUENCE = "com.trg.j2mehub.macro.SEQUENCE";
    public static final String EXTRA_KEY_CODE = "com.trg.j2mehub.macro.KEY_CODE";
    public static final String EXTRA_ACTION = "com.trg.j2mehub.macro.KEY_ACTION";
    public static final String EXTRA_DOWN_OFFSET = "com.trg.j2mehub.macro.DOWN_OFFSET";
    public static final String EXTRA_EVENT_OFFSET = "com.trg.j2mehub.macro.EVENT_OFFSET";
}
