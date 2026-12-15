package app.memorylane;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

final class CollectionStore extends SQLiteOpenHelper {
    CollectionStore(Context context) {
        super(context, "collection.db", null, 2);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE items (id TEXT PRIMARY KEY NOT NULL, title TEXT NOT NULL, "
                + "story TEXT NOT NULL, cover TEXT NOT NULL, dates TEXT NOT NULL, "
                + "CHECK(length(trim(title)) > 0 OR length(cover) > 0))");
        createEvents(db);
    }

    private void createEvents(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE events (seq INTEGER PRIMARY KEY, item TEXT NOT NULL REFERENCES items(id), "
                + "day TEXT NOT NULL, action TEXT NOT NULL, recipient TEXT NOT NULL, reminder TEXT)");
        db.execSQL("CREATE INDEX item_events ON events(item,seq)");
    }

    void record(String key, String action, String recipient, String reminder) {
        ContentValues row = new ContentValues();
        row.put("item", key);
        row.put("day", java.time.LocalDate.now().toString());
        row.put("action", action);
        row.put("recipient", recipient);
        row.put("reminder", reminder);
        getWritableDatabase().insertOrThrow("events", null, row);
    }

    Cursor history(String key) {
        return getReadableDatabase().rawQuery("SELECT action,recipient,day,reminder FROM events "
                + "WHERE item=? ORDER BY seq DESC", new String[]{key});
    }

    Cursor loans() {
        return getReadableDatabase().rawQuery("SELECT item,title,recipient,reminder FROM events JOIN items "
                + "ON item=id WHERE seq IN (SELECT MAX(seq) FROM events GROUP BY item) AND action='Lent to'", null);
    }

    @Override public void onUpgrade(SQLiteDatabase db, int from, int to) {
        if (from < 2) createEvents(db);
    }

    boolean hasCover(String uri) {
        try (Cursor match = getReadableDatabase().rawQuery("SELECT 1 FROM items WHERE cover=? LIMIT 1",
                new String[]{uri})) {
            return match.moveToFirst();
        }
    }

    Cursor browse() {
        return getReadableDatabase().rawQuery("SELECT id,title,cover,substr(story,1,120) FROM items ORDER BY rowid DESC", null);
    }

    Cursor open(String id) {
        return getReadableDatabase().rawQuery("SELECT title,story,cover,dates FROM items WHERE id=?", new String[]{id});
    }

    void appendThought(String key, String sentence) {
        getWritableDatabase().execSQL("UPDATE items SET story=CASE WHEN story='' THEN ? "
                + "ELSE story || char(10) || ? END WHERE id=?", new Object[]{sentence, sentence, key});
    }

    void save(String id, boolean existing, String title, String story, String cover, String dates) {
        ContentValues values = new ContentValues();
        values.put("id", id);
        values.put("title", title);
        values.put("story", story);
        values.put("cover", cover);
        values.put("dates", dates);
        SQLiteDatabase db = getWritableDatabase();
        if (existing) {
            if (db.update("items", values, "id=?", new String[]{id}) != 1)
                throw new IllegalStateException("Entry missing");
        } else {
            db.insertOrThrow("items", null, values);
        }
    }
}
