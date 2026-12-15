package app.memorylane;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

final class CollectionStore extends SQLiteOpenHelper {
    CollectionStore(Context context) {
        super(context, "collection.db", null, 1);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE items (id TEXT PRIMARY KEY NOT NULL, title TEXT NOT NULL, "
                + "story TEXT NOT NULL, cover TEXT NOT NULL, dates TEXT NOT NULL, "
                + "CHECK(length(trim(title)) > 0 OR length(cover) > 0))");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int from, int to) {
        throw new IllegalStateException("Unsupported collection schema " + from);
    }

    boolean hasCover(String uri) {
        try (Cursor match = getReadableDatabase().rawQuery("SELECT 1 FROM items WHERE cover=? LIMIT 1",
                new String[]{uri})) {
            return match.moveToFirst();
        }
    }

    Cursor browse() {
        return getReadableDatabase().rawQuery("SELECT id,title FROM items ORDER BY rowid DESC", null);
    }

    Cursor open(String id) {
        return getReadableDatabase().rawQuery("SELECT title,story,cover,dates FROM items WHERE id=?", new String[]{id});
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
