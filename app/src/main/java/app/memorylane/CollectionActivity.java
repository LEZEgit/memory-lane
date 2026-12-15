package app.memorylane;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONException;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Locale;
import java.util.UUID;

public final class CollectionActivity extends Activity {
    private static final String[] PRECISIONS = {"Unknown", "Exact", "Approximate"};
    private CollectionStore store;
    LinearLayout page, dateList;
    private GalleryScreen gallery;
    boolean reviewing;
    private EditText title, story;
    private Button coverButton;
    private ImageView preview;
    String id, cover;
    private boolean existing;
    private final ArrayList<DateRow> rows = new ArrayList<>();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = new CollectionStore(this);
        gallery = new GalleryScreen(this, store);
        if (state != null && state.containsKey("id")) {
            editor(state.getString("id"), state.getBoolean("existing"), state.getString("title"),
                    state.getString("story"), state.getString("cover"), state.getString("dates"));
            dateChosen = state.getBoolean("dateChosen");
        } else if (getIntent().getBooleanExtra("loans", false)) loans();
        else home();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (id == null) return;
        state.putString("id", id);
        state.putBoolean("existing", existing);
        state.putBoolean("dateChosen", dateChosen);
        state.putString("title", value(title));
        state.putString("story", value(story));
        state.putString("cover", cover);
        state.putString("dates", dates(false).toString());
    }

    void screen(String heading) {
        gallery.stop();
        reviewing = false;
        if (id == null) {
            rows.clear();
            title = story = null;
            preview = null;
            coverButton = null;
            statusPanel = historyPanel = dateList = null;
        }
        listingLoans = false;
        homeCovers.clear();
        atHome = false;
        chatting = false;
        setTitle(heading);
        ScrollView scroll = new ScrollView(this);
        page = column();
        int pad = Math.round(16 * getResources().getDisplayMetrics().density);
        page.setPadding(pad, pad, pad, pad);
        page.setFocusableInTouchMode(true);
        scroll.addView(page);
        LinearLayout root = column();
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        if (id == null) button(root, "Talk", () -> talk("", null));
        setContentView(root);
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    Button button(LinearLayout parent, String caption, Runnable action) {
        Button button = new Button(this);
        button.setText(caption);
        button.setAllCaps(false);
        button.setOnClickListener(v -> action.run());
        parent.addView(button);
        return button;
    }

    private EditText field(LinearLayout parent, String caption, String initial) {
        TextView label = new TextView(this);
        label.setText(caption);
        parent.addView(label);
        EditText input = new EditText(this);
        input.setId(View.generateViewId());
        label.setLabelFor(input.getId());
        input.setSingleLine(true);
        input.setText(initial);
        parent.addView(input);
        return input;
    }

    private static String value(EditText input) {
        return input.getText().toString().trim();
    }

    private boolean chatting, atHome;
    private final ArrayList<ImageView> homeCovers = new ArrayList<>();

    private android.content.SharedPreferences preferences() {
        return getSharedPreferences("home", MODE_PRIVATE);
    }

    private void home() {
        id = null;
        rows.clear();
        screen("Memory Lane");
        atHome = true;
        HomeSelection selection = new HomeSelection(store, preferences(), new java.util.Random());
        if (selection.cards.isEmpty()) {
            note(page, "What’s one thing that brings back a memory?").setTextSize(26);
        }
        for (String key : selection.cards) {
            try (Cursor item = store.open(key)) {
                if (!item.moveToFirst()) continue;
                if (selection.cards.indexOf(key) > 0) note(page, "You also bought these").setTextSize(21);
                String name = item.getString(0), text = item.getString(1), uri = item.getString(2);
                String dates = item.getString(3);
                LinearLayout card = column();
                card.setBackgroundColor(0xfffff7e9);
                card.setPadding(24, 20, 24, 20);
                page.addView(card);
                if (!uri.isEmpty()) {
                    ImageView image = new ImageView(this);
                    image.setMaxHeight(Math.round(210 * getResources().getDisplayMetrics().density));
                    image.setAdjustViewBounds(true);
                    image.setTag(uri);
                    image.setContentDescription("Memory cover");
                    homeCovers.add(image);
                    refreshImage(image);
                    image.setOnClickListener(v -> open(key));
                    actionsOnHold(image, key);
                    card.addView(image);
                }
                TextView heading = note(card, name.isEmpty() ? "Photo entry" : name);
                heading.setTextSize(25);
                heading.setTextColor(0xff204d46);
                heading.setOnClickListener(v -> open(key));
                actionsOnHold(heading, key);
                if (!text.isEmpty()) {
                    TextView excerpt = note(card, text);
                    excerpt.setMaxLines(3);
                    excerpt.setEllipsize(android.text.TextUtils.TruncateAt.END);
                }
                button(card, "Open item", () -> open(key));
                button(card, "Revisit that day", () -> gallery.revisit(key, dates));
                card.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
                    public boolean onPreDraw() {
                        if (card.getLocalVisibleRect(new android.graphics.Rect())) {
                            selection.displayed(key);
                            card.getViewTreeObserver().removeOnPreDrawListener(this);
                        }
                        return true;
                    }
                });
            }
        }
        addButton();
        button(page, "Browse collection", this::browse);
        button(page, "Find product photos", gallery::start);
    }

    private void refreshImage(ImageView image) {
        Bitmap photo = GalleryAccess.preview(getContentResolver(), Uri.parse((String) image.getTag()));
        if (photo == null) {
            image.setImageResource(android.R.drawable.ic_menu_gallery);
            image.setContentDescription("Unavailable · open item to relink");
        } else image.setImageBitmap(photo);
    }

    private void actionsOnHold(View view, String key) {
        view.setOnLongClickListener(v -> { actions(key); return true; });
    }

    private LinearLayout statusPanel, historyPanel;
    private boolean listingLoans;

    private void loans() {
        id = null;
        screen("Outstanding loans");
        listingLoans = true;
        button(page, "My collection", this::browse);
        try (Cursor loans = store.loans()) {
            if (loans.getCount() == 0) note(page, "No outstanding loans");
            while (loans.moveToNext()) {
                String key = loans.getString(0);
                String title = loans.getString(1);
                button(page, (title.isEmpty() ? "Photo entry" : title) + " · " + loans.getString(2)
                        + (loans.isNull(3) ? "" : " · " + loans.getString(3)), () -> open(key));
                button(page, "Mark returned", () -> record(key, "Returned", "", null));
            }
        }
    }

    private void showHistory(String key) {
        statusPanel.removeAllViews();
        historyPanel.removeAllViews();
        try (Cursor events = store.history(key)) {
            if (events.getCount() == 0) note(statusPanel, "With you");
            else note(historyPanel, "History · newest first");
            while (events.moveToNext()) {
                String event = events.getString(0) + " " + events.getString(1);
                if (events.isFirst()) {
                    note(statusPanel, event + (events.isNull(3) ? "" : " · Reminder " + events.getString(3)));
                    if ("Lent to".equals(events.getString(0)))
                        button(statusPanel, "Mark returned", () -> record(key, "Returned", "", null));
                }
                note(historyPanel, events.getString(2) + " · " + event);
            }
        }
    }

    private void record(String key, String action, String person, String day) {
        store.record(key, action, person, day);
        LoanReminder.update(this, key, day);
        if (day != null && android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 43);
        if (listingLoans) loans();
        else if (key.equals(id)) showHistory(key);
        else Toast.makeText(this, action + " " + person, Toast.LENGTH_SHORT).show();
    }

    private void recipient(String key, boolean lend) {
        LinearLayout form = column();
        form.setPadding(36, 12, 36, 12);
        EditText person = field(form, "Name", "");
        EditText reminder = lend ? field(form, "Reminder (optional) · YYYY-MM-DD", "") : null;
        String action = lend ? "Lent to" : "Gave away";
        android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this).setTitle(action)
                .setView(form).setPositiveButton("Confirm", null).setNegativeButton("Cancel", null).show();
        dialog.getButton(-1).setOnClickListener(v -> {
            if (value(person).isEmpty()) { person.setError("Enter a name"); return; }
            String day = reminder == null || value(reminder).isEmpty() ? null : value(reminder);
            if (day != null) {
                try {
                    LocalDate date = LocalDate.parse(day);
                    if (date.isBefore(LocalDate.now()) || day.length() != 10) {
                        reminder.setError("Use today or a future date");
                        return;
                    }
                } catch (DateTimeParseException invalid) {
                    reminder.setError("Use YYYY-MM-DD");
                    return;
                }
            }
            record(key, action, value(person), day);
            dialog.dismiss();
        });
    }

    private void actions(String key) {
        android.content.SharedPreferences prefs = preferences();
        int rating = prefs.getInt("rating:" + key, 0);
        boolean hidden = prefs.getBoolean("hidden:" + key, false);
        boolean lent;
        try (Cursor events = store.history(key)) {
            lent = events.moveToFirst() && "Lent to".equals(events.getString(0));
        }
        String[] options = {rating == 1 ? "Remove favorite" : "Favorite",
                rating == -1 ? "Show normally" : "Show less",
                hidden ? "Show on home" : "Hide from home", lent ? "Mark returned" : "Lent to", "Gave away"};
        new android.app.AlertDialog.Builder(this).setTitle("Item actions")
                .setItems(options, (dialog, index) -> {
                    if (index >= 3) {
                        if (index == 3 && lent) record(key, "Returned", "", null);
                        else recipient(key, index == 3);
                        return;
                    }
                    if (index == 2) prefs.edit().putBoolean("hidden:" + key, !hidden).apply();
                    else {
                        int next = index == 0 ? 1 : -1;
                        prefs.edit().putInt("rating:" + key, rating == next ? 0 : next).apply();
                    }
                    if (atHome) home();
                    else Toast.makeText(this, "Preference saved", Toast.LENGTH_SHORT).show();
                }).show();
    }

    TextView note(LinearLayout parent, String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(17);
        view.setPadding(8, 16, 8, 16);
        parent.addView(view);
        return view;
    }

    private boolean connected() {
        android.net.ConnectivityManager manager = getSystemService(android.net.ConnectivityManager.class);
        // The scripted build has no INTERNET permission, so its UID can have no default route.
        for (android.net.Network network : manager.getAllNetworks()) {
            android.net.NetworkCapabilities caps = manager.getNetworkCapabilities(network);
            if (caps != null && caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET))
                return true;
        }
        return false;
    }

    private void confirmThought(String key, String sentence) {
        try (Cursor entry = store.open(key)) {
            if (!entry.moveToFirst()) return;
            String name = entry.getString(0);
            LinearLayout content = column();
            if (name.isEmpty()) {
                ImageView image = new ImageView(this);
                image.setAdjustViewBounds(true);
                image.setMaxHeight(300);
                image.setImageBitmap(GalleryAccess.preview(getContentResolver(), Uri.parse(entry.getString(2))));
                content.addView(image);
                name = "Photo entry · " + key.substring(0, 8);
            }
            note(content, "Append to " + name + "?");
            note(content, "“" + sentence + "”");
            ScrollView scroll = new ScrollView(this);
            scroll.addView(content);
            new android.app.AlertDialog.Builder(this).setTitle("Remember this sentence?")
                    .setView(scroll).setNegativeButton("Cancel", null)
                    .setPositiveButton("Save sentence", (dialog, which) -> {
                        store.appendThought(key, sentence);
                        Toast.makeText(this, "Added to story", Toast.LENGTH_SHORT).show();
                    }).show();
        }
    }

    private void chooseDestination(String key, String sentence) {
        if (key != null) { confirmThought(key, sentence); return; }
        ArrayList<String> names = new ArrayList<>(), keys = new ArrayList<>();
        try (Cursor items = store.browse()) {
            while (items.moveToNext()) {
                keys.add(items.getString(0));
                names.add((items.getString(1).isEmpty() ? "Photo entry" : items.getString(1))
                        + " · " + items.getString(0).substring(0, 8));
            }
        }
        if (keys.isEmpty()) Toast.makeText(this, "Add an item first", Toast.LENGTH_SHORT).show();
        else new android.app.AlertDialog.Builder(this).setTitle("Which item?")
                .setItems(names.toArray(new String[0]), (dialog, i) -> confirmThought(keys.get(i), sentence)).show();
    }

    private void chooseSentence(String key, String text) {
        java.text.BreakIterator iterator = java.text.BreakIterator.getSentenceInstance();
        iterator.setText(text);
        ArrayList<String> sentences = new ArrayList<>();
        int start = iterator.first();
        for (int end = iterator.next(); end != java.text.BreakIterator.DONE; start = end, end = iterator.next())
            sentences.add(text.substring(start, end).trim());
        if (sentences.size() == 1) chooseDestination(key, sentences.get(0));
        else new android.app.AlertDialog.Builder(this).setTitle("Choose one sentence")
                .setItems(sentences.toArray(new String[0]),
                        (dialog, i) -> chooseDestination(key, sentences.get(i))).show();
    }

    private void talk(String excerpt, String key) {
        id = null;
        screen("Talk");
        chatting = true;
        TalkSession session = new TalkSession(TalkSession.DEMO, excerpt);
        button(page, "End chat", this::browse);
        note(page, "Practice chat · scripted replies. Nothing is sent or saved automatically.");
        if (!excerpt.isEmpty()) note(page, excerpt);
        TextView welcome = note(page, "Want to talk about a memory or how today went?");
        button(page, "Skip prompt", () -> welcome.setVisibility(View.GONE));
        LinearLayout transcript = column();
        page.addView(transcript);
        EditText message = field(page, "Your message", "");
        message.setSaveEnabled(false);
        message.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        TextView status = note(page, connected() ? "" : "Talk needs a connection.");
        Button send = button(page, "Send", () -> {});
        send.setOnClickListener(v -> {
            String text = value(message);
            if (text.isEmpty()) return;
            try {
                String answer = session.send(text, connected());
                note(transcript, "You · " + text);
                button(transcript, "Remember a sentence", () -> chooseSentence(key, text));
                note(transcript, answer);
                message.setText("");
                status.setText("");
                send.setText("Send");
            } catch (IOException unavailable) {
                status.setText("Couldn’t send. Check your connection and try again.");
                send.setText("Retry");
            }
        });
    }

    private void addButton() {
        button(page, "Add an item", () -> editor(UUID.randomUUID().toString(), false, "", "", "", "[[\"\",0,\"\"]]"));
        }

    void browse() {
        id = null;
        rows.clear();
        screen("My collection");
        button(page, "Home", this::home);
        button(page, "Outstanding loans", this::loans);
        addButton();
        button(page, "Find product photos", gallery::start);
        try (Cursor items = store.browse()) {
            while (items.moveToNext()) {
                String key = items.getString(0);
                String name = items.getString(1);
                actionsOnHold(button(page, name.isEmpty() ? "Photo entry" : name, () -> open(key)), key);
            }
        }
    }

    void open(String key) {
        try (Cursor item = store.open(key)) {
            if (item.moveToFirst()) editor(key, true, item.getString(0), item.getString(1),
                    item.getString(2), item.getString(3));
        }
    }

    private void editor(String key, boolean saved, String name, String text, String uri, String dateData) {
        id = key;
        dateChosen = false;
        existing = saved;
        cover = uri;
        rows.clear();
        screen(saved ? "Edit item" : "Add an item");
        if (saved) {
            button(page, "⋮  Item actions", () -> actions(key));
            statusPanel = column();
            historyPanel = column();
            page.addView(statusPanel);
            showHistory(key);
        }
        if (saved) button(page, "Revisit that day", () -> {
            JSONArray chosen = dates(true);
            if (chosen != null && chosen.toString().equals(dateData)
                    && value(title).equals(name) && value(story).equals(text) && cover.equals(uri)) gallery.revisit(key, dateData);
            else Toast.makeText(this, "Save changes before revisiting", Toast.LENGTH_SHORT).show();
        });
        title = field(page, "Title", name);
        preview = new ImageView(this);
        preview.setAdjustViewBounds(true);
        preview.setMaxHeight(Math.round(220 * getResources().getDisplayMetrics().density));
        preview.setContentDescription("Item cover");
        page.addView(preview);
        if (saved) actionsOnHold(preview, key);
        coverButton = button(page, "Choose cover", () -> {
            startActivityForResult(GalleryAccess.chooseOne(), 1);
        });
        showCover();
        story = field(page, "Story (optional)", text);
        story.setSingleLine(false);
        story.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        dateList = column();
        page.addView(dateList);
        try {
            JSONArray list = new JSONArray(dateData);
            for (int i = 0; i < list.length(); i++) {
                JSONArray row = list.getJSONArray(i);
                addDate(row.getString(0), row.getInt(1), row.getString(2));
            }
        } catch (JSONException error) { throw new IllegalStateException(error); }
        button(page, "Add another date", () -> addDate("", 0, ""));
        button(page, "Save item", this::save);
        button(page, "Cancel", this::browse);
        if (saved) {
            page.addView(historyPanel);
            String excerpt = name.isEmpty() ? text : text.isEmpty() ? name : name + "\n" + text;
            note(page, excerpt.isEmpty() ? "No saved title or story. Chat starts without text."
                    : "Share only this saved text with practice chat");
            if (!excerpt.isEmpty()) note(page, excerpt);
            button(page, "Add this to chat", () -> {
                JSONArray chosen = dates(true);
                if (chosen != null && chosen.toString().equals(dateData) && value(title).equals(name)
                        && value(story).equals(text) && cover.equals(uri)) talk(excerpt, key);
                else Toast.makeText(this, "Save changes before sharing", Toast.LENGTH_SHORT).show();
            });
        }
    }

    private void showCover() {
        preview.setImageDrawable(null);
        preview.setVisibility(View.GONE);
        coverButton.setText(cover.isEmpty() ? "Choose cover" : "Relink cover");
        if (cover.isEmpty()) return;
        Uri uri = Uri.parse(cover);
        Bitmap bitmap = GalleryAccess.preview(getContentResolver(), uri);
        if (bitmap == null) coverButton.setText("Cover unavailable - Relink");
        else {
            preview.setImageBitmap(bitmap);
            preview.setVisibility(View.VISIBLE);
        }
    }

    private boolean resumeGallery;

    @Override protected void onStop() {
        if (reviewing) {
            resumeGallery = true;
            gallery.stop();
        }
        super.onStop();
    }

    @Override protected void onResume() {
        super.onResume();
        if (resumeGallery && reviewing) gallery.render(true);
        resumeGallery = false;
        if (id != null) showCover();
        for (ImageView image : homeCovers) refreshImage(image);
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == 43 && (results.length == 0 || results[0] != android.content.pm.PackageManager.PERMISSION_GRANTED))
            Toast.makeText(this, "Notifications off. Check Outstanding loans for reminders.", Toast.LENGTH_LONG).show();
        if (code == 42 && reviewing) gallery.render(true);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != 1 || result != RESULT_OK || data == null || data.getData() == null || id == null) return;
        Uri uri = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            cover = uri.toString();
            showCover();
            if (!existing && !dateChosen) suggestCoverDate(uri);
        } catch (SecurityException error) {
            Toast.makeText(this, "Could not keep access to this image. Choose another.", Toast.LENGTH_LONG).show();
        }
    }

    private boolean dateChosen;

    private void suggestCoverDate(Uri uri) {
        if (rows.size() > 1) return;
        if (!rows.isEmpty()) {
            DateRow first = rows.get(0);
            if (first.precision.getSelectedItemPosition() != 0
                    || !value(first.label).isEmpty() || !value(first.day).isEmpty()) return;
        }
        try (InputStream stream = getContentResolver().openInputStream(uri)) {
            if (stream == null) return;
            String captured = new ExifInterface(stream).getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL);
            if (captured == null) return;
            DateTimeFormatter format = DateTimeFormatter.ofPattern("uuuu:MM:dd HH:mm:ss", Locale.ROOT)
                    .withResolverStyle(ResolverStyle.STRICT);
            LocalDate date = LocalDateTime.parse(captured.trim(), format).toLocalDate();
            if (date.getYear() < 1) return;
            if (rows.isEmpty()) addDate("", 1, date.toString());
            else {
                DateRow first = rows.get(0);
                first.precision.setSelection(1);
                first.day.setText(date.toString());
            }
        } catch (IOException | RuntimeException ignored) {
            // A cover can be used even when its capture date is unavailable.
        }
    }

    private static class DateRow {
        EditText label, day;
        Spinner precision;
    }

    private void addDate(String label, int precision, String day) {
        LinearLayout group = column();
        dateList.addView(group);
        DateRow row = new DateRow();
        rows.add(row);
        row.label = field(group, "Date label (optional)", label);
        row.precision = new Spinner(this);
        row.precision.setContentDescription("Date precision");
        row.precision.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, PRECISIONS));
        group.addView(row.precision);
        row.precision.setSelection(precision);
        row.day = field(group, "Date", day);
        row.precision.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onNothingSelected(AdapterView<?> parent) {}
            public void onItemSelected(AdapterView<?> parent, View v, int pos, long key) {
                if (pos == 0 && !value(row.day).isEmpty()) {
                    dateChosen = true;
                    row.day.setText("");
                }
                row.day.setEnabled(pos != 0);
                row.day.setHint(pos == 0 ? "Unknown" : pos == 1 ? "YYYY-MM-DD" : "YYYY, YYYY-MM or YYYY-MM-DD");
            }
        });
        button(group, "Remove date", () -> {
            dateChosen = true;
            rows.remove(row);
            dateList.removeView(group);
        });
    }

    private JSONArray dates(boolean validate) {
        JSONArray list = new JSONArray();
        for (DateRow row : rows) {
            int precision = row.precision.getSelectedItemPosition();
            String day = value(row.day);
            if (validate && precision != 0) {
                try {
                    if (precision == 2 && day.matches("[0-9]{4}")) Year.parse(day);
                    else if (precision == 2 && day.length() == 7) YearMonth.parse(day);
                    else LocalDate.parse(day);
                } catch (DateTimeParseException error) {
                    row.day.setError("Enter a valid date in the format shown");
                    row.day.requestFocus();
                    return null;
                }
            }
            if (validate && precision == 0 && value(row.label).isEmpty()) continue;
            list.put(new JSONArray().put(value(row.label)).put(precision).put(validate && precision == 0 ? "" : day));
        }
        return list;
    }

    private void save() {
        if (value(title).isEmpty() && cover.isEmpty()) {
            title.setError("Add a title or choose a cover");
            title.requestFocus();
            return;
        }
        JSONArray list = dates(true);
        if (list == null) return;
        store.save(id, existing, value(title), value(story), cover, list.toString());
        browse();
    }

    @Override public void onBackPressed() {
        if (reviewing) gallery.done();
        else if (id != null || chatting || listingLoans) browse();
        else if (!atHome) home();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        gallery.close();
        store.close();
        super.onDestroy();
    }
}
