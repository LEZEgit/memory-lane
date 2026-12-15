package app.memorylane;

import android.content.SharedPreferences;
import android.database.Cursor;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

final class HomeSelection {
    final List<String> cards = new ArrayList<>();
    private final SharedPreferences prefs;

    HomeSelection(CollectionStore store, SharedPreferences prefs, Random random) {
        this.prefs = prefs;
        List<String> eligible = new ArrayList<>();
        try (Cursor items = store.browse()) {
            while (items.moveToNext()) {
                String key = items.getString(0);
                if (!prefs.getBoolean("hidden:" + key, false)) eligible.add(key);
            }
        }
        if (eligible.isEmpty()) return;
        String previous = prefs.getString("featured", "");
        List<String> draw = new ArrayList<>();
        for (String key : eligible) {
            if (eligible.size() > 1 && key.equals(previous)) continue;
            int preference = prefs.getInt("rating:" + key, 0);
            int weight = preference > 0 ? 9 : preference < 0 ? 1 : 3;
            draw.addAll(Collections.nCopies(weight, key));
        }
        String featured = draw.get(random.nextInt(draw.size()));
        cards.add(featured);
        eligible.remove(featured);
        long visit = prefs.getLong("visits", 0) + 1;
        prefs.edit().putString("featured", featured).putLong("visits", visit).apply();
        if (visit % 3 == 0 && !eligible.isEmpty())
            cards.add(Collections.min(eligible, (a, b) -> Long.compare(last(a), last(b))));
    }

    private long last(String key) { return prefs.getLong("shown:" + key, 0); }

    void displayed(String key) {
        prefs.edit().putLong("shown:" + key, prefs.getLong("visits", 0)).apply();
    }
}
