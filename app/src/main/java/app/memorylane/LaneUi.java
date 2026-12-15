package app.memorylane;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;

abstract class LaneUi extends Activity {
    static final int PAPER = 0xfffaf8f2, WHITE = 0xfffffefa, INK = 0xff193e35,
            GREEN = 0xff215746, SOFT = 0xffe4eee5, MUTED = 0xff556960, BORDER = 0xffdfe3d9;
    static final Typeface BOOK = Typeface.create("serif", Typeface.NORMAL);
    static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    LinearLayout page, root, header;
    ScrollView scroll;

    int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    GradientDrawable shape(int color, int radius, int outline) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        if (outline != 0) bg.setStroke(dp(1), outline);
        return bg;
    }

    Drawable ripple(int color, int radius, int outline) {
        return new RippleDrawable(ColorStateList.valueOf(0x22215542), shape(color, radius, outline), null);
    }

    LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout row(LinearLayout parent) {
        LinearLayout l = new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        parent.addView(l, -1, -2);
        return l;
    }

    void flex(View view) { view.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1)); }

    void gap(View view, int top, int bottom) {
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) view.getLayoutParams();
        lp.topMargin = dp(top);
        lp.bottomMargin = dp(bottom);
        view.setLayoutParams(lp);
    }

    void panel(LinearLayout parent, LinearLayout card) {
        card.setBackground(shape(WHITE, 23, BORDER));
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        parent.addView(card, -1, -2);
        gap(card, 4, 14);
    }

    void rounded(ImageView photo) {
        photo.setBackground(shape(SOFT, 16, 0));
        photo.setClipToOutline(true);
    }

    ImageView valley(LinearLayout parent) {
        ImageView art = new ImageView(this);
        art.setImageResource(R.drawable.valley);
        art.setScaleType(ImageView.ScaleType.CENTER_CROP);
        rounded(art);
        parent.addView(art, -1, dp(186));
        return art;
    }

    TextView label(LinearLayout parent, String text, int size, int color, Typeface font) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(size);
        label.setTextColor(color);
        label.setTypeface(font);
        label.setLineSpacing(0, 1.08f);
        parent.addView(label);
        return label;
    }

    void section(LinearLayout parent, String text) {
        TextView title = label(parent, text, 12, GREEN, MEDIUM);
        title.setLetterSpacing(.12f);
        title.setAllCaps(true);
        gap(title, 12, 8);
    }

    Drawable icon(int resource, int color) {
        Drawable d = getDrawable(resource).mutate();
        d.setTint(color);
        return d;
    }

    void layout(String title) {
        root = column();
        root.setBackgroundColor(PAPER);
        header = row(root);
        header.setPadding(dp(14), dp(9), dp(18), dp(9));
        boolean home = title.equals("Memory Lane");
        if (home) {
            ImageView mark = new ImageView(this);
            mark.setImageResource(R.drawable.lane);
            header.addView(mark, dp(38), dp(38));
        } else {
            ImageButton back = new ImageButton(this);
            back.setImageResource(R.drawable.ic_back);
            back.setContentDescription("Go back");
            back.setBackground(ripple(PAPER, 24, 0));
            back.setOnClickListener(v -> onBackPressed());
            header.addView(back, dp(48), dp(48));
        }
        TextView name = label(header, title, home ? 26 : 23, INK, BOOK);
        name.setPadding(dp(home ? 12 : 3), 0, 0, 0);
        flex(name);
        header.setMinimumHeight(dp(68));
        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        page = column();
        int pad = Math.max(dp(20), (getResources().getDisplayMetrics().widthPixels - dp(580)) / 2);
        page.setPadding(pad, dp(6), pad, dp(26));
        page.setFocusableInTouchMode(true);
        scroll.addView(page);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    Button button(LinearLayout parent, String caption, Runnable action) {
        Button b = new Button(this);
        b.setText(caption);
        b.setAllCaps(false);
        b.setStateListAnimator(null);
        b.setElevation(0);
        b.setLetterSpacing(0);
        b.setTextSize(15);
        b.setTypeface(MEDIUM);
        b.setMinimumHeight(dp(50));
        b.setMinHeight(dp(50));
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setOnClickListener(v -> action.run());
        parent.addView(b, -1, -2);
        gap(b, 5, 5);
        paintButton(b, SOFT, GREEN, 0);
        return b;
    }

    void paintButton(Button b, int bg, int fg, int symbol) {
        b.setTextColor(fg);
        b.setBackground(ripple(bg, 16, bg == WHITE ? BORDER : 0));
        b.setPadding(dp(14), dp(10), dp(14), dp(10));
        b.setCompoundDrawablePadding(dp(9));
        b.setCompoundDrawablesRelativeWithIntrinsicBounds(symbol == 0 ? null : icon(symbol, fg),
                null, null, null);
    }

    Button primary(Button b) { paintButton(b, GREEN, WHITE, 0); return b; }

    Button quiet(Button b) { paintButton(b, 0, GREEN, 0); return b; }

    Button actionRow(LinearLayout parent, String caption, int symbol, Runnable action) {
        Button b = button(parent, caption, action);
        paintButton(b, WHITE, INK, symbol);
        b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        b.setCompoundDrawablesRelativeWithIntrinsicBounds(icon(symbol, GREEN), null,
                icon(R.drawable.ic_forward, MUTED), null);
        b.setMinHeight(dp(60));
        return b;
    }

    void navigation(int active, Runnable home, Runnable browse, Runnable talk) {
        LinearLayout bar = row(root);
        bar.setBackgroundColor(WHITE);
        bar.setElevation(dp(6));
        bar.setPadding(dp(16), dp(7), dp(16), dp(7));
        String[] names = {"Home", "Collection", "Talk"};
        int[] icons = {R.drawable.ic_house, R.drawable.ic_shelf, R.drawable.ic_chat};
        Runnable[] actions = {home, browse, talk};
        for (int i = 0; i < names.length; i++) {
            Button b = button(bar, names[i], actions[i]);
            flex(b);
            boolean selected = active == i;
            int color = selected ? GREEN : MUTED;
            b.setSelected(selected);
            b.setTextColor(color);
            b.setBackground(ripple(selected ? SOFT : WHITE, 18, 0));
            b.setPadding(0, dp(6), 0, dp(6));
            b.setCompoundDrawablesWithIntrinsicBounds(null, icon(icons[i], color), null, null);
            b.setCompoundDrawablePadding(dp(3));
            b.setTextSize(12);
        }
    }

    EditText field(LinearLayout parent, String caption, String initial) {
        TextView label = label(parent, caption, 14, INK, MEDIUM);
        gap(label, 12, 6);
        EditText input = new EditText(this);
        input.setId(View.generateViewId());
        label.setLabelFor(input.getId());
        input.setSingleLine(true);
        input.setText(initial);
        input.setTextSize(16);
        input.setTextColor(INK);
        input.setHintTextColor(MUTED);
        StateListDrawable bg = new StateListDrawable();
        bg.addState(new int[]{android.R.attr.state_focused}, shape(WHITE, 14, GREEN));
        bg.addState(new int[]{}, shape(WHITE, 14, 0xffcdd6cb));
        input.setBackground(bg);
        input.setPadding(dp(14), dp(12), dp(14), dp(12));
        input.setMinimumHeight(dp(50));
        parent.addView(input, -1, -2);
        return input;
    }
}
