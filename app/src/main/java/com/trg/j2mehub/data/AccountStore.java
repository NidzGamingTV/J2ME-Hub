package com.trg.j2mehub.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/** Local profile database. Game saves/RMS will remain engine-owned and profile-scoped. */
public final class AccountStore extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "j2me_hub.db";
    private static final int DATABASE_VERSION = 1;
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
                "created_at INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Future schema changes must use additive migrations; never drop user profiles.
    }

    public long add(String displayName, String gameTitle, String inGameName) {
        ContentValues values = new ContentValues();
        values.put("display_name", AccountProfileRules.normalize(displayName));
        values.put("game_title", AccountProfileRules.normalize(gameTitle));
        values.put("in_game_name", AccountProfileRules.normalize(inGameName));
        values.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insertOrThrow(TABLE, null, values);
    }

    public List<AccountProfile> getAll() {
        List<AccountProfile> profiles = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(
                TABLE,
                new String[]{"_id", "display_name", "game_title", "in_game_name", "jar_uri", "created_at"},
                null, null, null, null, "created_at DESC, _id DESC")) {
            while (cursor.moveToNext()) {
                profiles.add(new AccountProfile(
                        cursor.getLong(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3),
                        cursor.isNull(4) ? null : cursor.getString(4),
                        cursor.getLong(5)));
            }
        }
        return profiles;
    }

    public int setJarUri(long profileId, String uri) {
        ContentValues values = new ContentValues();
        values.put("jar_uri", uri);
        return getWritableDatabase().update(TABLE, values, "_id = ?",
                new String[]{String.valueOf(profileId)});
    }

    public int delete(long profileId) {
        return getWritableDatabase().delete(TABLE, "_id = ?",
                new String[]{String.valueOf(profileId)});
    }
}
