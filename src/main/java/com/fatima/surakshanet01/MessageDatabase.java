package com.fatima.surakshanet01;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.List;

public class MessageDatabase extends SQLiteOpenHelper {

    private static final String DB_NAME    = "surakshanet.db";
    private static final int    DB_VERSION = 1;
    private static final String TABLE      = "messages";

    private static MessageDatabase instance;

    private MessageDatabase(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    public static synchronized MessageDatabase getInstance(Context context) {
        if (instance == null) instance = new MessageDatabase(context);
        return instance;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + "message_id    TEXT PRIMARY KEY,"
                + "content       TEXT,"
                + "sender_addr   TEXT,"
                + "sender_name   TEXT,"
                + "timestamp     INTEGER,"
                + "type          INTEGER,"
                + "delivered     INTEGER DEFAULT 0"
                + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }

    // ── Write ──────────────────────────────────────────────────────────────

    public void insertMessage(Message message) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv  = new ContentValues();
        cv.put("message_id",  message.getMessageId());
        cv.put("content",     message.getContent());
        cv.put("sender_addr", message.getSenderAddress());
        cv.put("sender_name", message.getSenderName());
        cv.put("timestamp",   message.getTimestamp());
        cv.put("type",        message.getType());
        cv.put("delivered",   message.isDelivered() ? 1 : 0);
        db.insertWithOnConflict(TABLE, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }

    // ── Read ───────────────────────────────────────────────────────────────

    public List<Message> getAllMessages() {
        List<Message> list = new ArrayList<>();
        SQLiteDatabase db  = getReadableDatabase();
        Cursor cursor = db.query(TABLE, null, null, null,
                null, null, "timestamp ASC");

        while (cursor.moveToNext()) {
            Message m = new Message(
                    cursor.getString(cursor.getColumnIndexOrThrow("message_id")),
                    cursor.getString(cursor.getColumnIndexOrThrow("content")),
                    cursor.getString(cursor.getColumnIndexOrThrow("sender_addr")),
                    cursor.getString(cursor.getColumnIndexOrThrow("sender_name")),
                    cursor.getLong(cursor.getColumnIndexOrThrow("timestamp")),
                    cursor.getInt(cursor.getColumnIndexOrThrow("type"))
            );
            list.add(m);
        }
        cursor.close();
        return list;
    }

    public boolean messageExists(String messageId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE, new String[]{"message_id"},
                "message_id = ?", new String[]{messageId},
                null, null, null);
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }

    public void clearAll() {
        getWritableDatabase().execSQL("DELETE FROM " + TABLE);
    }
}
