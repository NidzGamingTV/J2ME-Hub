package com.trg.j2mehub.runtime;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Stores macros and active recording state per account profile. */
public final class MacroStore {
    private static final String PREFS = "hub_profile_macros_v1";
    private static final Object LOCK = new Object();

    private MacroStore() {}

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    @SuppressLint("ApplySharedPref")
    public static void startRecording(Context context, long profileId, String name) {
        requireProfile(profileId);
        String safeName = normalizeName(name);
        synchronized (LOCK) {
            prefs(context).edit()
                    .putString(activeNameKey(profileId), safeName)
                    .putString(activeEventsKey(profileId), "")
                    .putBoolean(activeKey(profileId), true)
                    .commit();
        }
    }

    public static void appendCaptured(Context context, long profileId, int keyCode, int action,
                                      long downOffset, long eventOffset) {
        if (profileId <= 0L) return;
        synchronized (LOCK) {
            SharedPreferences preferences = prefs(context);
            if (!preferences.getBoolean(activeKey(profileId), false)) return;
            String encoded = preferences.getString(activeEventsKey(profileId), "");
            MacroSequence current = MacroSequence.decode(encoded);
            if (current.size() >= MacroSequence.MAX_EVENTS) {
                preferences.edit().putBoolean(activeKey(profileId), false).apply();
                return;
            }
            ArrayList<MacroEvent> events = new ArrayList<>(current.getEvents());
            try {
                events.add(new MacroEvent(keyCode, action, downOffset, eventOffset));
                preferences.edit().putString(activeEventsKey(profileId),
                        new MacroSequence(events).encode()).apply();
            } catch (IllegalArgumentException ignored) {
                // Ignore malformed or out-of-order key event records.
            }
        }
    }

    @SuppressLint("ApplySharedPref")
    public static MacroSequence finishRecording(Context context, long profileId) {
        requireProfile(profileId);
        synchronized (LOCK) {
            SharedPreferences preferences = prefs(context);
            String name = preferences.getString(activeNameKey(profileId), "");
            String events = preferences.getString(activeEventsKey(profileId), "");
            preferences.edit().putBoolean(activeKey(profileId), false).remove(activeNameKey(profileId))
                    .remove(activeEventsKey(profileId)).apply();
            if (name.isEmpty()) return new MacroSequence(Collections.emptyList());
            MacroSequence sequence = MacroSequence.decode(events);
            preferences.edit().putString(macroKey(profileId, name), sequence.encode()).commit();
            return sequence;
        }
    }

    public static boolean isRecording(Context context, long profileId) {
        return profileId > 0L && prefs(context).getBoolean(activeKey(profileId), false);
    }

    public static List<String> getMacroNames(Context context, long profileId) {
        if (profileId <= 0L) return Collections.emptyList();
        String prefix = "macro_" + profileId + "_";
        ArrayList<String> names = new ArrayList<>();
        for (Map.Entry<String, ?> entry : prefs(context).getAll().entrySet()) {
            if (entry.getKey().startsWith(prefix)) names.add(entry.getKey().substring(prefix.length()));
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        return Collections.unmodifiableList(names);
    }

    public static MacroSequence load(Context context, long profileId, String name) {
        if (profileId <= 0L || name == null) return new MacroSequence(Collections.emptyList());
        return MacroSequence.decode(prefs(context).getString(macroKey(profileId, normalizeName(name)), ""));
    }

    public static Map<String, String> exportProfile(Context context, long profileId) {
        if (profileId <= 0L) return Collections.emptyMap();
        String prefix = "macro_" + profileId + "_";
        java.util.LinkedHashMap<String, String> result = new java.util.LinkedHashMap<>();
        for (Map.Entry<String, ?> entry : prefs(context).getAll().entrySet()) {
            if (entry.getKey().startsWith(prefix) && entry.getValue() instanceof String) {
                String name = entry.getKey().substring(prefix.length());
                result.put(name, (String) entry.getValue());
            }
        }
        return Collections.unmodifiableMap(result);
    }

    @SuppressLint("ApplySharedPref")
    public static void importProfile(Context context, long profileId, Map<String, String> macros) {
        requireProfile(profileId);
        if (macros == null || macros.isEmpty()) return;
        SharedPreferences.Editor editor = prefs(context).edit();
        int count = 0;
        for (Map.Entry<String, String> entry : macros.entrySet()) {
            if (count++ >= 100) break;
            try {
                String name = normalizeName(entry.getKey());
                MacroSequence sequence = MacroSequence.decode(entry.getValue());
                editor.putString(macroKey(profileId, name), sequence.encode());
            } catch (Exception ignored) {
                // Skip invalid macro records but preserve other valid entries.
            }
        }
        editor.commit();
    }

    public static void abortRecording(Context context, long profileId) {
        if (profileId <= 0L) return;
        prefs(context).edit().remove(activeKey(profileId))
                .remove(activeNameKey(profileId))
                .remove(activeEventsKey(profileId)).apply();
    }

    @SuppressLint("ApplySharedPref")
    public static void clearProfile(Context context, long profileId) {
        if (profileId <= 0L) return;
        String prefix = "macro_" + profileId + "_";
        SharedPreferences preferences = prefs(context);
        SharedPreferences.Editor editor = preferences.edit();
        for (String key : preferences.getAll().keySet()) {
            if (key.startsWith(prefix) || key.equals(activeKey(profileId))
                    || key.equals(activeNameKey(profileId)) || key.equals(activeEventsKey(profileId))) {
                editor.remove(key);
            }
        }
        editor.commit();
    }

    public static void delete(Context context, long profileId, String name) {
        if (profileId <= 0L || name == null) return;
        prefs(context).edit().remove(macroKey(profileId, normalizeName(name))).apply();
    }

    private static String normalizeName(String value) {
        if (value == null) throw new IllegalArgumentException("Macro name is required.");
        String normalized = value.trim().replaceAll("[^A-Za-z0-9 _-]", "");
        if (normalized.isEmpty() || normalized.length() > 40) {
            throw new IllegalArgumentException("Macro name must be 1–40 basic characters.");
        }
        return normalized;
    }

    private static void requireProfile(long profileId) {
        if (profileId <= 0L) throw new IllegalArgumentException("Profile ID must be positive.");
    }

    private static String macroKey(long id, String name) { return "macro_" + id + "_" + name; }
    private static String activeKey(long id) { return "recording_" + id; }
    private static String activeNameKey(long id) { return "recording_name_" + id; }
    private static String activeEventsKey(long id) { return "recording_events_" + id; }
}
