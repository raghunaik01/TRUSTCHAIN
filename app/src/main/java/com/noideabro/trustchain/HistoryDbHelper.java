package com.noideabro.trustchain;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class HistoryDbHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME =
            "trustchain_history.db";

    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_HISTORY = "history";

    public HistoryDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        String query =
                "CREATE TABLE IF NOT EXISTS " + TABLE_HISTORY + " (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "user_uid TEXT NOT NULL, " +
                        "document_type TEXT NOT NULL, " +
                        "title TEXT NOT NULL, " +
                        "result TEXT NOT NULL, " +
                        "report TEXT NOT NULL, " +
                        "created_at INTEGER NOT NULL" +
                        ")";

        db.execSQL(query);
    }

    @Override
    public void onUpgrade(
            SQLiteDatabase db,
            int oldVersion,
            int newVersion
    ) {
        // Preserve existing history records.
        // Add future database migrations here.
    }

    public long saveHistory(
            String userUid,
            String documentType,
            String title,
            String result,
            String report
    ) {

        if (userUid == null || userUid.trim().isEmpty()) {
            return -1;
        }

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("user_uid", userUid);
        values.put("document_type", documentType);
        values.put("title", title);
        values.put("result", result);
        values.put("report", report);
        values.put("created_at", System.currentTimeMillis());

        return db.insert(TABLE_HISTORY, null, values);
    }

    public Cursor getUserHistory(String userUid) {

        SQLiteDatabase db = getReadableDatabase();

        return db.query(
                TABLE_HISTORY,
                new String[]{
                        "id",
                        "user_uid",
                        "document_type",
                        "title",
                        "result",
                        "created_at"
                },
                "user_uid = ?",
                new String[]{userUid},
                null,
                null,
                "created_at DESC"
        );
    }

    public String getReport(int id, String userUid) {

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_HISTORY,
                new String[]{"report"},
                "id = ? AND user_uid = ?",
                new String[]{
                        String.valueOf(id),
                        userUid
                },
                null,
                null,
                null
        )) {

            if (cursor.moveToFirst()) {
                return cursor.getString(0);
            }
        }

        return null;
    }

    public int deleteHistory(int id, String userUid) {

        SQLiteDatabase db = getWritableDatabase();

        return db.delete(
                TABLE_HISTORY,
                "id = ? AND user_uid = ?",
                new String[]{
                        String.valueOf(id),
                        userUid
                }
        );
    }
}