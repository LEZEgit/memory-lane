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

    void start() {
        render(false);
        if (GalleryAccess.scope(host) == GalleryAccess.Scope.NONE) GalleryAccess.request(host, 42);
    }

    void render(boolean denied) {
        host.screen("Find product photos");
        int token = generation;
        LinearLayout page = host.page;
        host.button(page, "Done", host::browse);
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

    private void card(LinearLayout page, Uri uri, Bitmap bitmap, LocalDate day) {
        LinearLayout card = new LinearLayout(host);
        card.setOrientation(LinearLayout.VERTICAL);
        page.addView(card);
        ImageView photo = new ImageView(host);
        photo.setAdjustViewBounds(true);
        photo.setImageBitmap(bitmap);
        card.addView(photo);
        if (day != null) host.note(card, "Photo taken " + day + " · editable in collection");
        host.button(card, "Add", () -> {
            if (card.getParent() == null || store.hasCover(uri.toString())) return;
            JSONArray dates = new JSONArray();
            if (day != null) dates.put(new JSONArray().put("").put(1).put(day.toString()));
            store.save(UUID.randomUUID().toString(), false, "", "", uri.toString(), dates.toString());
            page.removeView(card);
            Toast.makeText(host, "Added to collection", Toast.LENGTH_SHORT).show();
        });
        host.button(card, "Skip", () -> page.removeView(card));
    }
}
