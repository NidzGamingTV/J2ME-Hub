package javax.microedition.shell;

import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;

import com.trg.j2mehub.runtime.SessionProcessManager;

/** Isolated Android process lane for the first live J2ME session. */
public final class SessionOneActivity extends MicroActivity {
    private long hubProfileId;

    @Override
    public void onCreate(Bundle state) {
        hubProfileId = getIntent().getLongExtra(SessionProcessManager.EXTRA_PROFILE_ID, 0L);
        super.onCreate(state);
    }

    @Override
    protected void onDestroy() {
        notifyHubSessionExited();
        super.onDestroy();
    }

    private void notifyHubSessionExited() {
        Intent exited = new Intent(SessionProcessManager.ACTION_SESSION_EXITED);
        exited.setComponent(new ComponentName(getPackageName(),
                "com.trg.j2mehub.runtime.SessionExitedReceiver"));
        exited.putExtra(SessionProcessManager.EXTRA_LANE, "PRIMARY");
        exited.putExtra(SessionProcessManager.EXTRA_PROFILE_ID, hubProfileId);
        sendBroadcast(exited);
    }
}
