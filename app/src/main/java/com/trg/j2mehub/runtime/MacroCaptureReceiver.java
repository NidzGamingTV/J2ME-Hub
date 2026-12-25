package com.trg.j2mehub.runtime;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Validates worker generation before persisting captured macro key events in the Hub process. */
public final class MacroCaptureReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !SessionMacroProtocol.ACTION_KEY_CAPTURED.equals(intent.getAction())) return;
        long profileId = intent.getLongExtra(SessionMacroProtocol.EXTRA_PROFILE_ID, 0L);
        long generation = intent.getLongExtra(SessionMacroProtocol.EXTRA_GENERATION, 0L);
        SessionProcessManager manager = new SessionProcessManager(context);
        SessionLanePool.Lane lane = manager.findLane(profileId);
        if (lane == null || manager.getGeneration(lane, profileId) != generation) return;
        MacroStore.appendCaptured(context, profileId,
                intent.getIntExtra(SessionMacroProtocol.EXTRA_KEY_CODE, 0),
                intent.getIntExtra(SessionMacroProtocol.EXTRA_ACTION, -1),
                intent.getLongExtra(SessionMacroProtocol.EXTRA_DOWN_OFFSET, -1L),
                intent.getLongExtra(SessionMacroProtocol.EXTRA_EVENT_OFFSET, -1L));
    }
}
