package com.trg.j2mehub.runtime;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.KeyEvent;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/** Records physical key input and replays bounded key timelines within one isolated worker. */
public final class SessionMacroRuntime {
    private final Activity activity;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long profileId;
    private long generation;
    private long recordStart;
    private boolean recording;
    private boolean registered;
    private final ArrayList<Runnable> playbackTasks = new ArrayList<>();
    private final Map<Integer, Integer> keyMap = new HashMap<>();

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null) return;
            long requestedId = intent.getLongExtra(SessionMacroProtocol.EXTRA_PROFILE_ID, 0L);
            long requestedGeneration = intent.getLongExtra(SessionMacroProtocol.EXTRA_GENERATION, 0L);
            if (!SessionLeaseToken.matches(profileId, requestedId, generation, requestedGeneration)) return;
            String action = intent.getAction();
            if (SessionMacroProtocol.ACTION_START_RECORD.equals(action)) {
                recording = true;
                recordStart = SystemClock.uptimeMillis();
            } else if (SessionMacroProtocol.ACTION_STOP_RECORD.equals(action)) {
                recording = false;
            } else if (SessionMacroProtocol.ACTION_PLAY.equals(action)) {
                play(intent.getStringExtra(SessionMacroProtocol.EXTRA_SEQUENCE));
            } else if (SessionMacroProtocol.ACTION_STOP_PLAYBACK.equals(action)) {
                stopPlayback();
            }
        }
    };

    public SessionMacroRuntime(Activity activity, long profileId, long generation) {
        if (activity == null) throw new IllegalArgumentException("Activity is required.");
        this.activity = activity;
        updateIdentity(profileId, generation);
    }

    public void register() {
        if (registered) return;
        IntentFilter filter = new IntentFilter();
        filter.addAction(SessionMacroProtocol.ACTION_START_RECORD);
        filter.addAction(SessionMacroProtocol.ACTION_STOP_RECORD);
        filter.addAction(SessionMacroProtocol.ACTION_PLAY);
        filter.addAction(SessionMacroProtocol.ACTION_STOP_PLAYBACK);
        ContextCompat.registerReceiver(activity, receiver, filter,
                ContextCompat.RECEIVER_NOT_EXPORTED);
        registered = true;
    }

    public void updateIdentity(long id, long workerGeneration) {
        profileId = id;
        generation = workerGeneration;
        recording = false;
        stopPlayback();
    }

    public void setKeyMap(String encoded) {
        keyMap.clear();
        if (encoded == null || encoded.trim().isEmpty()) return;
        String[] entries = encoded.split(",");
        for (String entry : entries) {
            String[] pair = entry.split("=", -1);
            if (pair.length != 2) continue;
            try {
                int source = Integer.parseInt(pair[0]);
                int target = Integer.parseInt(pair[1]);
                if (source > 0 && source <= 1024 && target > 0 && target <= 1024) {
                    keyMap.put(source, target);
                }
            } catch (NumberFormatException ignored) {
                // Ignore invalid per-profile keymap entries.
            }
        }
    }

    public KeyEvent remap(KeyEvent event) {
        if (event == null) return null;
        Integer target = keyMap.get(event.getKeyCode());
        if (target == null || target == event.getKeyCode()) return event;
        return new KeyEvent(event.getDownTime(), event.getEventTime(), event.getAction(),
                target, event.getRepeatCount(), event.getMetaState(), event.getDeviceId(),
                event.getScanCode(), event.getFlags(), event.getSource());
    }

    public void observe(KeyEvent event) {
        if (!recording || event == null
                || (event.getAction() != KeyEvent.ACTION_DOWN
                && event.getAction() != KeyEvent.ACTION_UP)) return;
        long now = SystemClock.uptimeMillis();
        Intent captured = new Intent(SessionMacroProtocol.ACTION_KEY_CAPTURED)
                .setPackage(activity.getPackageName())
                .putExtra(SessionMacroProtocol.EXTRA_PROFILE_ID, profileId)
                .putExtra(SessionMacroProtocol.EXTRA_GENERATION, generation)
                .putExtra(SessionMacroProtocol.EXTRA_KEY_CODE, event.getKeyCode())
                .putExtra(SessionMacroProtocol.EXTRA_ACTION, event.getAction())
                .putExtra(SessionMacroProtocol.EXTRA_DOWN_OFFSET,
                        Math.max(0L, event.getDownTime() - recordStart))
                .putExtra(SessionMacroProtocol.EXTRA_EVENT_OFFSET,
                        Math.max(0L, now - recordStart));
        activity.sendBroadcast(captured);
    }

    private void play(String encoded) {
        stopPlayback();
        final MacroSequence sequence;
        try {
            sequence = MacroSequence.decode(encoded);
        } catch (Exception error) {
            return;
        }
        long base = SystemClock.uptimeMillis();
        for (MacroEvent item : sequence.getEvents()) {
            Runnable task = () -> {
                long down = base + item.downOffsetMs;
                long event = base + item.eventOffsetMs;
                activity.dispatchKeyEvent(new KeyEvent(down, event, item.action,
                        item.keyCode, 0));
            };
            playbackTasks.add(task);
            handler.postAtTime(task, base + item.eventOffsetMs);
        }
    }

    public void stopPlayback() {
        for (Runnable task : playbackTasks) handler.removeCallbacks(task);
        playbackTasks.clear();
    }

    public void close() {
        recording = false;
        stopPlayback();
        if (registered) {
            activity.unregisterReceiver(receiver);
            registered = false;
        }
    }
}
