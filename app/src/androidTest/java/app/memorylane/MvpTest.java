package app.memorylane;

import android.content.*;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.provider.MediaStore;
import android.widget.EditText;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.*;
import java.io.*;
import java.time.LocalDate;
import java.util.*;
import static androidx.test.espresso.Espresso.*;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.junit.Assert.*;
import static org.hamcrest.Matchers.*;

public class MvpTest {
    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
    private CollectionStore store;
    private final String key = UUID.randomUUID().toString();

    @Before public void setup() {
        Assume.assumeTrue(context.getPackageName().endsWith(".acceptance"));
        store = new CollectionStore(context);
    }
    @After public void close() { if (store != null) store.close(); }

    private void tap(String label) { onView(withText(label)).perform(scrollTo(), click()); }
    private void select(String label) { onView(withText(label)).perform(click()); }
    private void action(String label) { onView(withContentDescription("Item actions")).perform(click()); select(label); }

    @Test public void sessions() throws Exception {
        List<String> inputs = new ArrayList<>();
        TalkSession.Service service = (excerpt, turns) -> {
            inputs.add(excerpt + "|" + turns);
            return "reply";
        };
        TalkSession chat = new TalkSession(service, "Phone\nStory");
        try { chat.send("hello", false); fail(); } catch (IOException expected) {}
        chat.send("hello", true);
        chat.send("again", true);
        assertTrue(chat.send("I'm in immediate danger", false).contains("emergency services"));
        new TalkSession(service, "").send("fresh", true);
        assertEquals(Arrays.asList("Phone\nStory|[hello]", "Phone\nStory|[hello, reply, again]",
                "|[fresh]"), inputs);
    }

    @Test public void loansAndSaving() {
        store.save(key, false, "Camera", "A trip", "", "[]");
        try (ActivityScenario<CollectionActivity> screen = ActivityScenario.launch(CollectionActivity.class)) {
            screen.onActivity(a -> a.open(key));
            action("Lent to");
            onView(allOf(isAssignableFrom(EditText.class), hasSibling(withText("Reminder (optional) · YYYY-MM-DD")),
                    withParent(hasChildCount(4)), withParentIndex(1))).perform(replaceText("Dev"));
            select("Confirm");
            try (Cursor loans = store.loans()) { assertTrue(loans.moveToFirst()); }
            tap("Mark returned");
            action("Gave away");
            onView(isAssignableFrom(EditText.class)).perform(replaceText("Mira"));
            select("Confirm");
            try (Cursor events = store.history(key)) {
                assertEquals(3, events.getCount());
                assertTrue(events.moveToFirst());
                assertEquals("Mira", events.getString(1));
                assertTrue(events.moveToNext());
                assertEquals("Returned", events.getString(0));
            }
            try (Cursor loans = store.loans()) { assertFalse(loans.moveToFirst()); }
            tap("Add this to chat");
            onView(withText("Camera\nA trip")).check(matches(isDisplayed()));
            onView(isAssignableFrom(EditText.class)).perform(replaceText("A sunny day."));
            select("Send");
            tap("Remember a sentence");
            select("Cancel");
            assertEquals("A trip", story());
            tap("Remember a sentence");
            select("Save sentence");
            assertEquals("A trip\nA sunny day.", story());
            onView(allOf(withText("Talk"), isAssignableFrom(android.widget.Button.class))).perform(click());
            onView(withText("Camera\nA trip")).check(doesNotExist());
            onView(withText("You · A sunny day.")).check(doesNotExist());
        }
    }

    private String story() {
        try (Cursor item = store.open(key)) { assertTrue(item.moveToFirst()); return item.getString(1); }
    }

    @Test public void galleryAndDates() throws Exception {
        ContentResolver resolver = context.getContentResolver();
        ContentValues image = new ContentValues();
        image.put(MediaStore.Images.Media.DISPLAY_NAME, key + ".png");
        image.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        image.put(MediaStore.Images.Media.DATE_TAKEN, System.currentTimeMillis());
        Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, image);
        assertNotNull(uri);
        try {
            Bitmap bitmap = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888);
            try (OutputStream stream = resolver.openOutputStream(uri)) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
            }
            try (ProductDetector detector = new ProductDetector(context)) {
                assertFalse(detector.accepts(bitmap));
            }
            assertNotNull(GalleryAccess.preview(resolver, uri));
            store.save(key, false, "", "Keep me", uri.toString(), "[]");
            try (ActivityScenario<CollectionActivity> screen = ActivityScenario.launch(CollectionActivity.class)) {
                screen.onActivity(a -> a.open(key));
                select("Save item");
                screen.onActivity(a -> a.open(key));
                tap("Revisit that day");
                select("Cancel");
                action("Hide from home");
                assertFalse(new HomeSelection(store, context.getSharedPreferences("home", 0),
                        new Random()).cards.contains(key));
                action("Show on home");
            }
        } finally { resolver.delete(uri, null, null); }
        assertNull(GalleryAccess.preview(resolver, uri));
        assertEquals("Keep me", story());
    }

    @Test public void titleOnly() {
        String title = "Subscription " + key;
        try (ActivityScenario<CollectionActivity> screen = ActivityScenario.launch(CollectionActivity.class)) {
            tap("Add an item");
            onView(allOf(isAssignableFrom(EditText.class), withParentIndex(1), hasSibling(withText("Story (optional)")))).perform(replaceText(title));
            select("Save item");
            tap(title);
            screen.recreate();
            onView(allOf(withText(title), isAssignableFrom(EditText.class))).check(matches(isDisplayed()));
            action("Hide from home");
            select("Cancel");
            select("Home");
            onView(withText(title)).check(doesNotExist());
            select("Collection");
            tap(title);
            action("Show on home");
        }
    }

    @Test public void reviewDecisions() {
        try (ActivityScenario<CollectionActivity> screen = ActivityScenario.launch(CollectionActivity.class)) {
            screen.onActivity(a -> {
                GalleryScreen review = new GalleryScreen(a, store);
                Bitmap bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
                Uri photo = Uri.parse("content://synthetic/" + key);
                int before;
                try (Cursor items = store.browse()) { before = items.getCount(); }
                android.widget.LinearLayout cards = new android.widget.LinearLayout(a);
                for (int i = 0; i < 3; i++)
                    review.card(cards, Uri.withAppendedPath(photo, "" + i), bitmap, null);
                android.view.ViewGroup first = (android.view.ViewGroup) cards.getChildAt(0);
                first.getChildAt(1).performClick();
                first.getChildAt(1).performClick();
                ((android.view.ViewGroup) cards.getChildAt(0)).getChildAt(2).performClick();
                review.done();
                try (Cursor items = store.browse()) { assertEquals(before + 1, items.getCount()); }
                assertTrue(store.hasCover(photo + "/0"));
                assertFalse(store.hasCover(photo + "/1"));
                assertFalse(store.hasCover(photo + "/2"));
                review.close();
            });
        }
    }

    @Test public void labeledDays() {
        InstrumentationRegistry.getInstrumentation().getUiAutomation().grantRuntimePermission(
                context.getPackageName(), android.os.Build.VERSION.SDK_INT >= 33 ?
                "android.permission.READ_MEDIA_IMAGES" : "android.permission.READ_EXTERNAL_STORAGE");
        store.save(key, false, "Subscription", "A new start", "",
                "[[\"Paycheck\",1,\"2020-05-10\"],[\"Unboxing\",1,\"2020-06-14\"]]");
        try (ActivityScenario<CollectionActivity> screen = ActivityScenario.launch(CollectionActivity.class)) {
            screen.onActivity(a -> a.open(key));
            tap("Revisit that day");
            select("Paycheck · 2020-05-10");
            onView(withText("2020-05-10")).check(matches(isDisplayed()));
            tap("Widen to a week");
            onView(withText("2020-05-07 – 2020-05-13")).check(matches(isDisplayed()));
            tap("Done");
            tap("Revisit that day");
            select("Unboxing · 2020-06-14");
            onView(withText("2020-06-14")).check(matches(isDisplayed()));
            onView(withText("Subscription\nA new start")).check(matches(isDisplayed()));
        }
    }

    @Test public void rotationAndActiveGift() {
        SharedPreferences prefs = context.getSharedPreferences(key, 0);
        store.save(key, false, "Watch", "", "", "[]");
        store.save(key + "b", false, "Book", "", "", "[]");
        store.save(key + "c", false, "Pen", "", "", "[]");
        prefs.edit().putInt("rating:" + key, 1).putBoolean("hidden:" + key + "b", true).apply();
        Random random = new Random(42);
        String previous = "";
        for (int i = 0; i < 30; i++) {
            HomeSelection selection = new HomeSelection(store, prefs, random);
            assertFalse(selection.cards.contains(key + "b"));
            assertNotEquals(previous, selection.cards.get(0));
            previous = selection.cards.get(0);
            selection.displayed(previous);
            assertEquals(i + 1, prefs.getLong("shown:" + previous, 0));
        }
        String date = LocalDate.now().plusDays(1).toString();
        store.record(key, "Lent to", "Dev", date);
        LoanReminder.update(context, key, date);
        store.record(key, "Gave away", "Mira", null);
        LoanReminder.update(context, key, null);
        try (Cursor loans = store.loans()) { assertFalse(loans.moveToFirst()); }
    }
}
