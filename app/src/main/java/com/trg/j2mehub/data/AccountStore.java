package com.trg.j2mehub.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/** Local profile database. Schema upgrades preserve existing profile and JAR records. */
public final class AccountStore extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "j2me_hub.db";
    private static final int DATABASE_VERSION = 3;
    private static final String TABLE = "account_profiles";

    public AccountStore(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "display_name TEXT NOT NULL, " +
                "game_title TEXT NOT NULL, " +
                "in_game_name TEXT NOT NULL DEFAULT '', " +
                "jar_uri TEXT, " +
                "jar_asset_sha256 TEXT, " +
                "jar_file_path TEXT, " +
                "jar_file_name TEXT, " +
                "jar_size_bytes INTEGER NOT NULL DEFAULT 0, " +
                "created_at INTEGER NOT NULL, " +
                "group_name TEXT NOT NULL DEFAULT '', " +
                "settings_json TEXT NOT NULL DEFAULT '{}')");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + TABLE + " ADD COLUMN jar_asset_sha256 TEXT");
            db.execSQL("ALTER TABLE " + TABLE + " ADD COLUMN jar_file_path TEXT");
            db.execSQL("ALTER TABLE " + TABLE + " ADD COLUMN jar_file_name TEXT");
            db.execSQL("ALTER TABLE " + TABLE +
                    " ADD COLUMN jar_size_bytes INTEGER NOT NULL DEFAULT 0");
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE " + TABLE
                    + " ADD COLUMN group_name TEXT NOT NULL DEFAULT ''");
            db.execSQL("ALTER TABLE " + TABLE
                    + " ADD COLUMN settings_json TEXT NOT NULL DEFAULT '{}'");
        }
    }

    public long add(String displayName, String gameTitle, String inGameName) {
        return add(displayName, gameTitle, inGameName, "");
    }

    public long add(String displayName, String gameTitle, String inGameName, String groupName) {
        ContentValues values = new ContentValues();
        values.put("display_name", AccountProfileRules.normalize(displayName));
        values.put("game_title", AccountProfileRules.normalize(gameTitle));
        values.put("in_game_name", AccountProfileRules.normalize(inGameName));
        values.put("created_at", System.currentTimeMillis());
        values.put("group_name", AccountProfileRules.normalize(groupName));
        values.put("settings_json", "{}");
        return getWritableDatabase().insertOrThrow(TABLE, null, values);
    }

    public List<AccountProfile> getAll() {
        List<AccountProfile> profiles = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(
                TABLE,
                new String[]{"_id", "display_name", "game_title", "in_game_name",
                        "jar_uri", "jar_asset_sha256", "jar_file_path",
                        "jar_file_name", "jar_size_bytes", "created_at", "group_name", "settings_json"},
                null, null, null, null, "created_at DESC, _id DESC")) {
            while (cursor.moveToNext()) {
                profiles.add(new AccountProfile(
                        cursor.getLong(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3),
                        cursor.isNull(4) ? null : cursor.getString(4),
                        cursor.isNull(5) ? null : cursor.getString(5),
                        cursor.isNull(6) ? null : cursor.getString(6),
                        cursor.isNull(7) ? null : cursor.getString(7),
                        cursor.getLong(8),
                        cursor.getLong(9),
                        cursor.getString(10),
                        cursor.getString(11)));
            }
        }
        return profiles;
    }

    public int setGroupName(long profileId, String groupName) {
        ContentValues values = new ContentValues();
        values.put("group_name", AccountProfileRules.normalize(groupName));
        return getWritableDatabase().update(TABLE, values, "_id = ?",
                new String[]{String.valueOf(profileId)});
    }

    public int setSettingsJson(long profileId, String settingsJson) {
        ContentValues values = new ContentValues();
        values.put("settings_json", settingsJson == null ? "{}" : settingsJson);
        return getWritableDatabase().update(TABLE, values, "_id = ?",
                new String[]{String.valueOf(profileId)});
    }

    public int setJarAsset(long profileId, String uri, GameAsset asset) {
        if (asset == null) throw new IllegalArgumentException("Game asset is required.");
        ContentValues values = new ContentValues();
        values.put("jar_uri", uri);
        values.put("jar_asset_sha256", asset.sha256);
        values.put("jar_file_path", asset.filePath);
        values.put("jar_file_name", asset.fileName);
        values.put("jar_size_bytes", asset.sizeBytes);
        return getWritableDatabase().update(TABLE, values, "_id = ?",
                new String[]{String.valueOf(profileId)});
    }

    /** Assigns an existing central Game Vault entry to a profile without copying its JAR. */
    public int setGameAsset(long profileId, String gameTitle, GameAsset asset) {
        if (asset == null || gameTitle == null || gameTitle.trim().isEmpty()) {
            throw new IllegalArgumentException("A converted Vault game is required.");
        }
        ContentValues values = new ContentValues();
        values.put("game_title", AccountProfileRules.normalize(gameTitle));
        values.putNull("jar_uri");
        values.put("jar_asset_sha256", asset.sha256);
        values.put("jar_file_path", asset.filePath);
        values.put("jar_file_name", asset.fileName);
        values.put("jar_size_bytes", asset.sizeBytes);
        return getWritableDatabase().update(TABLE, values, "_id = ?",
                new String[]{String.valueOf(profileId)});
    }

    /** Kept for backward-compatible external-URI linking. */
    public int setJarUri(long profileId, String uri) {
        ContentValues values = new ContentValues();
        values.put("jar_uri", uri);
        values.putNull("jar_asset_sha256");
        values.putNull("jar_file_path");
        values.putNull("jar_file_name");
        values.put("jar_size_bytes", 0L);
        return getWritableDatabase().update(TABLE, values, "_id = ?",
                new String[]{String.valueOf(profileId)});
    }

    public int delete(long profileId) {
        return getWritableDatabase().delete(TABLE, "_id = ?",
                new String[]{String.valueOf(profileId)});
    }
}
