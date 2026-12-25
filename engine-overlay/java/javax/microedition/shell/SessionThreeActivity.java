package javax.microedition.shell;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.view.KeyEvent;

import androidx.core.content.ContextCompat;

import com.trg.j2mehub.runtime.SessionProcessManager;
import com.trg.j2mehub.runtime.SessionLeaseToken;
import com.trg.j2mehub.runtime.SessionSurfaceProtocol;
import com.trg.j2mehub.runtime.SessionMacroRuntime;

/** Isolated J2ME worker hosted as a transparent Activity inside the Hub task. */
public final class SessionThreeActivity extends MicroActivity {
    private long hubProfileId;
    private long hubSessionGeneration;
    private boolean closeReceiverRegistered;
    private SessionMacroRuntime macroRuntime;

    private final BroadcastReceiver closeReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null) return;
            long requestedId = intent.getLongExtra(SessionSurfaceProtocol.EXTRA_PROFILE_ID, 0L);
            long requestedGeneration = intent.getLongExtra(
                    SessionProcessManager.EXTRA_SESSION_GENERATION, 0L);
            if (!SessionLeaseToken.matches(hubProfileId, requestedId,
                    hubSessionGeneration, requestedGeneration)) return;
            if (SessionSurfaceProtocol.ACTION_CLOSE_SESSION.equals(intent.getAction())) {
                finish();
            } else if (SessionSurfaceProtocol.ACTION_RESIZE_SESSION.equals(intent.getAction())) {
                HubSurfaceHost.resize(SessionThreeActivity.this,
                        intent.getIntExtra(SessionSurfaceProtocol.EXTRA_WIDTH, 0),
                        intent.getIntExtra(SessionSurfaceProtocol.EXTRA_HEIGHT, 0));
            } else if (SessionSurfaceProtocol.ACTION_PAUSE_SESSION.equals(intent.getAction())) {
                MidletThread.pauseApp();
            } else if (SessionSurfaceProtocol.ACTION_RESUME_SESSION.equals(intent.getAction())) {
                MidletThread.resumeApp();
            } else if (SessionSurfaceProtocol.ACTION_APPLY_SETTINGS.equals(intent.getAction())) {
                if (macroRuntime != null) {
                    macroRuntime.setKeyMap(intent.getStringExtra(SessionSurfaceProtocol.EXTRA_KEYMAP));
                }
                applyHubProfileSettings(
                        intent.getIntExtra(SessionSurfaceProtocol.EXTRA_TARGET_FPS, 0),
                        intent.getFloatExtra(SessionSurfaceProtocol.EXTRA_RENDER_SCALE, 1.0f),
                        intent.getBooleanExtra(SessionSurfaceProtocol.EXTRA_KEEP_SCREEN_ON, false),
                        intent.getIntExtra(SessionSurfaceProtocol.EXTRA_BUTTON_OPACITY, 75),
                        intent.getStringExtra(SessionSurfaceProtocol.EXTRA_ORIENTATION));
            }
        }
    };

    @Override
    public void onCreate(Bundle state) {
        hubProfileId = getIntent().getLongExtra(SessionProcessManager.EXTRA_PROFILE_ID, 0L);
        hubSessionGeneration = getIntent().getLongExtra(
                SessionProcessManager.EXTRA_SESSION_GENERATION, 0L);
        IntentFilter filter = new IntentFilter();
        filter.addAction(SessionSurfaceProtocol.ACTION_CLOSE_SESSION);
        filter.addAction(SessionSurfaceProtocol.ACTION_RESIZE_SESSION);
        filter.addAction(SessionSurfaceProtocol.ACTION_PAUSE_SESSION);
        filter.addAction(SessionSurfaceProtocol.ACTION_RESUME_SESSION);
        filter.addAction(SessionSurfaceProtocol.ACTION_APPLY_SETTINGS);
        ContextCompat.registerReceiver(this, closeReceiver, filter,
                ContextCompat.RECEIVER_NOT_EXPORTED);
        closeReceiverRegistered = true;
        super.onCreate(state);
        macroRuntime = new SessionMacroRuntime(this, hubProfileId, hubSessionGeneration);
        macroRuntime.register();
        applyCurrentProfileSettings();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        hubProfileId = intent.getLongExtra(SessionProcessManager.EXTRA_PROFILE_ID, hubProfileId);
        hubSessionGeneration = intent.getLongExtra(
                SessionProcessManager.EXTRA_SESSION_GENERATION, hubSessionGeneration);
        if (macroRuntime != null) macroRuntime.updateIdentity(hubProfileId, hubSessionGeneration);
        applyCurrentProfileSettings();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        KeyEvent mapped = macroRuntime == null ? event : macroRuntime.remap(event);
        boolean handled = super.dispatchKeyEvent(mapped);
        if (macroRuntime != null) macroRuntime.observe(event);
        return handled;
    }

    @Override
    protected void onDestroy() {
        if (macroRuntime != null) {
            macroRuntime.close();
            macroRuntime = null;
        }
        if (closeReceiverRegistered) {
            unregisterReceiver(closeReceiver);
            closeReceiverRegistered = false;
        }
        notifyHubSessionExited();
        super.onDestroy();
        // A worker process hosts exactly one profile. Kill it after the MIDlet
        // is destroyed so J2ME Loader static state cannot leak into a later tab.
        android.os.Process.killProcess(android.os.Process.myPid());
    }

    private void applyCurrentProfileSettings() {
        Intent intent = getIntent();
        if (macroRuntime != null) {
            macroRuntime.setKeyMap(intent.getStringExtra(SessionSurfaceProtocol.EXTRA_KEYMAP));
        }
        applyHubProfileSettings(
                intent.getIntExtra(SessionSurfaceProtocol.EXTRA_TARGET_FPS, 0),
                intent.getFloatExtra(SessionSurfaceProtocol.EXTRA_RENDER_SCALE, 1.0f),
                intent.getBooleanExtra(SessionSurfaceProtocol.EXTRA_KEEP_SCREEN_ON, false),
                intent.getIntExtra(SessionSurfaceProtocol.EXTRA_BUTTON_OPACITY, 75),
                intent.getStringExtra(SessionSurfaceProtocol.EXTRA_ORIENTATION));
    }

    private void notifyHubSessionExited() {
        Intent exited = new Intent(SessionProcessManager.ACTION_SESSION_EXITED);
        exited.setComponent(new ComponentName(getPackageName(),
                "com.trg.j2mehub.runtime.SessionExitedReceiver"));
        exited.putExtra(SessionProcessManager.EXTRA_LANE, "TERTIARY");
        exited.putExtra(SessionProcessManager.EXTRA_PROFILE_ID, hubProfileId);
        exited.putExtra(SessionProcessManager.EXTRA_SESSION_GENERATION, hubSessionGeneration);
        sendBroadcast(exited);
    }
}
