package com.studiospace.app.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.studiospace.app.R;

import java.util.function.Consumer;

/** Общие визуальные примитивы, чтобы экраны не дублировали разметку. */
public final class UiKit {
    private final Context context;
    private final int ink, muted, accent;

    public UiKit(Context context) {
        this.context = context;
        this.ink = context.getColor(R.color.ink);
        this.muted = context.getColor(R.color.muted);
        this.accent = context.getColor(R.color.accent);
    }

    public int ink() { return ink; }    public int muted() { return muted; }
    public int accent() { return accent; }
    public int danger() { return context.getColor(R.color.danger); }
    public int done() { return context.getColor(R.color.done); }
    public int overdue() { return context.getColor(R.color.overdue); }
    public Context context() { return context; }

    public int dp(int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    @SuppressWarnings("unchecked")
    public <T extends View> T inflate(int layout) {
        return (T) android.view.LayoutInflater.from(context).inflate(layout, null, false);
    }

    @SuppressWarnings("unchecked")
    public <T extends View> T inflate(int layout, android.view.ViewGroup parent) {
        return (T) android.view.LayoutInflater.from(context).inflate(layout, parent, false);
    }

    public static void text(View root, int id, String value) {
        ((TextView) root.findViewById(id)).setText(value);
    }

    public LinearLayout column() { return inflate(R.layout.item_column); }
    public LinearLayout row() { return inflate(R.layout.item_row); }

    public TextView label(String value, int size, int tint, boolean bold) {
        TextView view = inflate(R.layout.item_label);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(tint);
        if (bold) {
            view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            if (size >= 24) {
                view.setTypeface(context.getResources().getFont(R.font.unbounded), Typeface.BOLD);
            }
        }
        return view;
    }

    public void add(LinearLayout parent, View element, int gap) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(gap);
        parent.addView(element, params);
    }

    public void weight(LinearLayout row, View element) {
        row.addView(element, new LinearLayout.LayoutParams(0, -2, 1f));
    }

    public TextView button(String title, boolean strong, Runnable action) {
        TextView view = inflate(R.layout.item_button);
        view.setText(title);
        view.setBackgroundResource(strong ? R.drawable.bg_primary_ripple : R.drawable.bg_secondary_ripple);
        view.setTextColor(strong ? context.getColor(R.color.on_primary) : ink);
        view.setOnClickListener(v -> action.run());
        return view;
    }

    public void action(LinearLayout parent, String title, boolean strong, Runnable run) {
        add(parent, button(title, strong, run), 10);
    }

    public void heading(LinearLayout parent, String title) {
        add(parent, label(title, 26, ink, true), 16);
    }

    public void section(LinearLayout parent, String title) {
        add(parent, label(title, 19, ink, true), 10);
    }

    public void note(LinearLayout parent, String value) {
        add(parent, label(value, 14, muted, false), 12);
    }

    public LinearLayout card(LinearLayout parent, int background) {
        LinearLayout box = inflate(R.layout.item_card);
        box.setBackgroundResource(background);
        add(parent, box, 10);
        return box;
    }

    public void check(LinearLayout parent, String title, boolean current, Consumer<Boolean> change) {
        CheckBox box = inflate(R.layout.item_checkbox);
        box.setText(title);
        box.setTextColor(ink);
        box.setChecked(current);
        box.setOnCheckedChangeListener((view, checked) -> change.accept(checked));
        add(parent, box, 6);
    }

    public ImageView iconButton(int icon, Runnable run) {
        ImageView view = new ImageView(context);
        view.setImageResource(icon);
        view.setImageTintList(android.content.res.ColorStateList.valueOf(ink));
        view.setPadding(dp(9), dp(9), dp(9), dp(9));
        view.setBackgroundResource(R.drawable.bg_row_ripple);
        view.setClickable(true);
        view.setFocusable(true);
        view.setOnClickListener(v -> run.run());
        view.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
        return view;
    }

    public TextView segment(String title, boolean active, Runnable run) {        TextView view = label(title, 14, active ? accent : muted, active);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(10), dp(10), dp(10), dp(10));
        view.setBackgroundResource(active ? R.drawable.bg_tab : R.drawable.bg_row_ripple);
        view.setClickable(true);
        view.setFocusable(true);
        view.setOnClickListener(v -> run.run());
        return view;
    }

    public void link(LinearLayout parent, String title, Runnable action) {
        TextView view = label(title, 14, accent, true);
        view.setPadding(dp(2), dp(10), dp(2), dp(10));
        view.setClickable(true);
        view.setFocusable(true);
        view.setOnClickListener(v -> action.run());
        add(parent, view, 4);
    }

    public void sectionRow(LinearLayout parent, String title, String linkTitle, Runnable action) {
        LinearLayout line = row();
        weight(line, label(title, 19, ink, true));
        TextView more = label(linkTitle, 14, accent, false);
        more.setGravity(Gravity.END);
        more.setPadding(dp(10), dp(6), dp(2), dp(6));
        more.setClickable(true);
        more.setFocusable(true);
        more.setOnClickListener(v -> action.run());
        line.addView(more);
        add(parent, line, 10);
    }

    public EditText field(LinearLayout parent, String title, String initial, int type) {
        add(parent, label(title, 13, ink, true), 4);
        EditText value = inflate(R.layout.item_input);
        value.setText(initial);
        value.setHint(title);
        value.setInputType(type);
        add(parent, value, 13);
        return value;
    }

    public EditText field(LinearLayout parent, String title, String initial) {
        return field(parent, title, initial,
                android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
    }

    /** Добавляет иконку глаза и переключение видимости пароля. */
    public void passwordToggle(EditText field, boolean initiallyVisible) {
        final boolean[] visible = {initiallyVisible};
        applyPasswordState(field, visible[0]);
        field.setOnTouchListener((view, event) -> {
            if (event.getAction() != android.view.MotionEvent.ACTION_UP) return false;
            android.graphics.drawable.Drawable end = field.getCompoundDrawablesRelative()[2];
            if (end == null) return false;
            float start = field.getWidth() - field.getPaddingEnd()
                    - end.getIntrinsicWidth() - field.getCompoundDrawablePadding();
            if (event.getX() < start) return false;
            visible[0] = !visible[0];
            applyPasswordState(field, visible[0]);
            return true;
        });
    }

    private void applyPasswordState(EditText field, boolean visible) {
        field.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0,
                visible ? R.drawable.ic_eye_off : R.drawable.ic_eye, 0);
        field.setCompoundDrawablePadding(dp(8));
        field.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | (visible ? android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                : android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD));
        field.setSelection(field.getText().length());
    }

    public static String value(EditText field) {
        return field.getText().toString().trim();
    }
}
