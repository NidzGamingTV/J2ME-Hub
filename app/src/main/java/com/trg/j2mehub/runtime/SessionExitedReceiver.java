package com.trg.j2mehub.runtime;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Clears a lane reservation when its isolated MIDlet Activity is destroyed. */
public final class SessionExitedReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null ||
                !SessionProcessManager.ACTION_SESSION_EXITED.equals(intent.getAction())) return;
        String lane = intent.getStringExtra(SessionProcessManager.EXTRA_LANE);
        long profileId = intent.getLongExtra(SessionProcessManager.EXTRA_PROFILE_ID, 0L);
        long generation = intent.getLongExtra(SessionProcessManager.EXTRA_SESSION_GENERATION, 0L);
        SessionProcessManager.releaseFromExitBroadcast(context, lane, profileId, generation);
    }
}
