package com.trg.j2mehub.data;

/** A source JAR and its one-time converted representation in the central Game Vault. */
public final class VaultGame {
    public final GameAsset asset;
    public final String title;
    public final String vendor;
    public final String version;
    public final String appPath;
    public final boolean converted;

    public VaultGame(GameAsset asset, String title, String vendor,
                     String version, String appPath, boolean converted) {
        if (asset == null) throw new IllegalArgumentException("Vault asset is required.");
        this.asset = asset;
        this.title = safe(title, asset.fileName);
        this.vendor = vendor == null ? "" : vendor.trim();
        this.version = version == null ? "" : version.trim();
        this.appPath = appPath == null ? "" : appPath.trim();
        this.converted = converted;
    }

    public boolean isSelectable() {
        return converted && !title.trim().isEmpty()
                && asset.sha256 != null && asset.sha256.matches("[a-f0-9]{64}")
                && !appPath.isEmpty() && !appPath.equals(".") && !appPath.equals("..")
                && !appPath.contains("/") && !appPath.contains("\\");
    }

    public String displayName() {
        return title + " · " + asset.fileName;
    }

    private static String safe(String value, String fallback) {
        if (value != null && !value.trim().isEmpty()) return value.trim();
        if (fallback == null || fallback.trim().isEmpty()) return "Unconverted JAR";
        return fallback.toLowerCase(java.util.Locale.ROOT).endsWith(".jar")
                ? fallback.substring(0, fallback.length() - 4) : fallback;
    }
}
