package com.trg.j2mehub.data;

/** Saved per-profile game configuration; engine adapters apply supported fields at launch. */
public final class ProfileSettings {
    public final int targetFps;
    public final float renderScale;
    public final boolean soundEnabled;
    public final boolean keepScreenOn;
    public final int buttonOpacity;
    public final String orientation;

    public ProfileSettings(int targetFps, float renderScale, boolean soundEnabled,
                           boolean keepScreenOn, int buttonOpacity, String orientation) {
        this.targetFps = clamp(targetFps, 0, 60);
        this.renderScale = clamp(renderScale, 0.5f, 1.0f);
        this.soundEnabled = soundEnabled;
        this.keepScreenOn = keepScreenOn;
        this.buttonOpacity = clamp(buttonOpacity, 10, 100);
        this.orientation = normalizeOrientation(orientation);
    }

    public static ProfileSettings defaults() {
        return new ProfileSettings(20, 0.85f, true, false, 75, "AUTO");
    }

    public static ProfileSettings decode(String encoded) {
        if (encoded == null || encoded.trim().isEmpty()) return defaults();
        try {
            String[] parts = encoded.split(";", -1);
            if (parts.length != 6 || !"v1".equals(parts[0])) return defaults();
            return new ProfileSettings(
                    Integer.parseInt(parts[1]),
                    Float.parseFloat(parts[2]),
                    Boolean.parseBoolean(parts[3]),
                    Boolean.parseBoolean(parts[4]),
                    Integer.parseInt(parts[5].split(",", -1)[0]),
                    parts[5].contains(",") ? parts[5].substring(parts[5].indexOf(',') + 1) : "AUTO"
            );
        } catch (Exception ignored) {
            return defaults();
        }
    }

    public String encode() {
        return "v1;" + targetFps + ";" + renderScale + ";" + soundEnabled + ";"
                + keepScreenOn + ";" + buttonOpacity + "," + orientation;
    }

    private static String normalizeOrientation(String value) {
        if ("PORTRAIT".equalsIgnoreCase(value)) return "PORTRAIT";
        if ("LANDSCAPE".equalsIgnoreCase(value)) return "LANDSCAPE";
        return "AUTO";
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
