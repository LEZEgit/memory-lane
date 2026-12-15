package app.memorylane;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.provider.Settings;
import android.widget.*;
import org.json.JSONArray;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class GalleryScreen {
    private final CollectionActivity host;
    private final CollectionStore store;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private volatile int generation;

    GalleryScreen(CollectionActivity host, CollectionStore store) {
        this.host = host;
        this.store = store;
    }

    void stop() { generation++; }
    void close() { stop(); worker.shutdownNow(); }

    private String item;
    private LocalDate center;
    private boolean week;
    private int offset;

    void revisit(String key, String dates) {
        try {
            JSONArray list = new JSONArray(dates);
            if (list.length() < 2) {
                choose(key, list.optJSONArray(0));
                return;
            }
            String[] options = new String[list.length()];
            for (int i = 0; i < options.length; i++) {
                JSONArray row = list.getJSONArray(i);
                options[i] = row.getString(0) + " · " + (row.getInt(1) == 0 ? "Unknown" :
                        (row.getInt(1) == 2 ? "Around " : "") + row.getString(2));
            }
            new android.app.AlertDialog.Builder(host).setTitle("Which date?")
                    .setItems(options, (dialog, index) -> choose(key, list.optJSONArray(index))).show();
        } catch (org.json.JSONException invalid) { throw new IllegalStateException(invalid); }
    }

    private void choose(String key, JSONArray row) {
        if (row != null && row.optInt(1) == 1) {
            nearby(key, LocalDate.parse(row.optString(2)));
            return;
        }
        LocalDate initial = LocalDate.now();
        if (row != null && row.optInt(1) == 2) {
            String date = row.optString(2);
            initial = LocalDate.parse(date + (date.length() == 4 ? "-01-01" : date.length() == 7 ? "-01" : ""));
        }
        new android.app.DatePickerDialog(host, (view, y, m, d) -> nearby(key, LocalDate.of(y, m + 1, d)),
                initial.getYear(), initial.getMonthValue() - 1, initial.getDayOfMonth()).show();
    }

    private void nearby(String key, LocalDate date) {
        item = key;
        center = date;
        week = false;
        offset = 0;
        request();
    }

    void start() {
        item = null;
        request();
    }

    private void request() {
        render(false);
        if (GalleryAccess.scope(host) == GalleryAccess.Scope.NONE) GalleryAccess.request(host, 42);
    }

    void render(boolean denied) {
        host.id = null;
        host.screen(item == null ? "Find product photos" : "Revisit that day");
        host.reviewing = true;
        int token = generation;
        LinearLayout page = host.page;
        host.button(page, "Done", this::done);
        if (item != null) {
            try (android.database.Cursor entry = store.open(item)) {
                if (entry.moveToFirst()) host.note(page, entry.getString(0) + "\n" + entry.getString(1));
            }
            host.note(page, week ? center.minusDays(3) + " – " + center.plusDays(3) : center.toString());
            if (!week) host.button(page, "Widen to a week", () -> {
                week = true;
                offset = 0;
                render(true);
            });
            showPins(page);
        }
        GalleryAccess.Scope scope = GalleryAccess.scope(host);
        if (scope == GalleryAccess.Scope.NONE) {
            host.note(page, "Allow photo access in Settings → Permissions → Photos to search. "
                    + "You can still add a title or choose one photo from Add an item.");
            if (denied) host.button(page, "Open settings", () -> host.startActivity(new Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + host.getPackageName()))));
            return;
        }
        if (scope == GalleryAccess.Scope.SELECTED)
            host.button(page, "Choose accessible photos", () -> GalleryAccess.request(host, 42));
        TextView status = host.note(page, "Looking on this device…");
        if (item != null) {
            loadDays(token, page, status, item, center, week ? 3 : 0, offset);
            return;
        }
        worker.execute(() -> {
            if (token != generation) return;
            int[] count = {0};
            try (ProductDetector detector = new ProductDetector(host)) {
                GalleryAccess.visitAccessible(host, (uri, millis) -> {
                    if (token != generation) return false;
                    if (store.hasCover(uri.toString())) return true;
                    Bitmap bitmap = GalleryAccess.preview(host.getContentResolver(), uri);
                    if (bitmap == null || !detector.accepts(bitmap)) return true;
                    LocalDate day = millis == null ? null :
                            Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate();
                    host.runOnUiThread(() -> {
                        if (token == generation) card(page, uri, bitmap, day);
                    });
                    return ++count[0] < 5;
                });
                host.runOnUiThread(() -> {
                    if (token == generation) status.setText(count[0] == 0 ?
                            "No clear product photos found." : "Only photos you add will be remembered.");
                });
            } catch (IOException | RuntimeException failure) {
                host.runOnUiThread(() -> {
                    if (token == generation) status.setText("Search unavailable. Try again or add a photo manually.");
                });
            }
        });
    }

    void done() {
        if (item == null) host.browse();
        else host.open(item);
    }

    private android.content.SharedPreferences pins() {
        return host.getSharedPreferences("pins", 0);
    }

    private void showPins(LinearLayout page) {
        for (String reference : pins().getStringSet(item, java.util.Collections.emptySet())) {
            host.button(page, "View pinned photo", () -> {
                Bitmap photo = GalleryAccess.preview(host.getContentResolver(), Uri.parse(reference));
                ImageView image = new ImageView(host);
                image.setImageBitmap(photo);
                new android.app.AlertDialog.Builder(host).setTitle(photo == null ? "Unavailable" : "Pinned photo")
                        .setView(image).setPositiveButton("Close", null).show();
            });
        }
    }

    private void loadDays(int token, LinearLayout page, TextView status, String key,
                          LocalDate date, int radius, int skip) {
        worker.execute(() -> {
            int[] seen = {0};
            GalleryAccess.visitAccessible(host, (uri, millis) -> {
                if (token != generation) return false;
                if (millis == null) return true;
                LocalDate day = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate();
                if (Math.abs(day.toEpochDay() - date.toEpochDay()) > radius) return true;
                if (++seen[0] <= skip) return true;
                if (seen[0] > skip + 8) return false;
                Bitmap image = GalleryAccess.preview(host.getContentResolver(), uri);
                if (image != null) host.runOnUiThread(() -> {
                    if (token != generation) return;
                    ImageView view = new ImageView(host);
                    host.rounded(view);
                    view.setImageBitmap(image);
                    view.setAdjustViewBounds(true);
                    page.addView(view);
                    Button pin = host.button(page, "Pin · " + day, () -> {
                        java.util.Set<String> refs = new java.util.HashSet<>(
                                pins().getStringSet(key, java.util.Collections.emptySet()));
                        refs.add(uri.toString());
                        pins().edit().putStringSet(key, refs).apply();
                        render(true);
                    });
                    if (pins().getStringSet(key, java.util.Collections.emptySet()).contains(uri.toString())) {
                        pin.setText("Pinned · " + day);
                        pin.setEnabled(false);
                    }
                });
                return true;
            });
            host.runOnUiThread(() -> {
                if (token != generation) return;
                status.setText(seen[0] == 0 ? "No accessible photos for these dates." : "");
                if (skip > 0) host.button(page, "Previous photos", () -> { offset -= 8; render(true); });
                if (seen[0] > skip + 8) host.button(page, "Next photos", () -> { offset += 8; render(true); });
            });
        });
    }

    void card(LinearLayout page, Uri uri, Bitmap bitmap, LocalDate day) {
        LinearLayout card = new LinearLayout(host);
        card.setOrientation(LinearLayout.VERTICAL);
        host.panel(page, card);
        ImageView photo = new ImageView(host);
        photo.setAdjustViewBounds(true);
        host.rounded(photo);
        photo.setImageBitmap(bitmap);
        card.addView(photo);
        if (day != null) host.note(card, "Photo taken " + day + " · editable in collection");
        host.primary(host.button(card, "Add", () -> {
            if (card.getParent() == null || store.hasCover(uri.toString())) return;
            JSONArray dates = new JSONArray();
            if (day != null) dates.put(new JSONArray().put("").put(1).put(day.toString()));
            store.save(UUID.randomUUID().toString(), false, "", "", uri.toString(), dates.toString());
            page.removeView(card);
            Toast.makeText(host, "Added to collection", Toast.LENGTH_SHORT).show();
        }));
        host.button(card, "Skip", () -> page.removeView(card));
    }
}
