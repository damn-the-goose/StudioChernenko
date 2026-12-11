package com.studiospace.app.ui.screens;

import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.studiospace.app.R;
import com.studiospace.app.domain.Statuses;
import com.studiospace.app.ui.ScreenHost;
import com.studiospace.app.ui.UiKit;

import org.json.JSONObject;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Список заказов с поиском и фильтрами. */
public final class TasksScreen {
    private static final Locale RU = Locale.forLanguageTag("ru");

    private final ScreenHost host;
    private final UiKit ui;

    public TasksScreen(ScreenHost host) {
        this.host = host;
        this.ui = host.ui();
    }

    public void show(LinearLayout content) {
        LinearLayout screen = ui.inflate(R.layout.screen_tasks);
        ui.add(content, screen, 0);
        UiKit.text(screen, R.id.orders_title, host.client() ? "Мои заказы" : "Все задачи");

        EditText search = screen.findViewById(R.id.orders_search);
        search.setText(host.query());
        search.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_search, 0, 0, 0);
        search.setCompoundDrawablePadding(ui.dp(10));

        LinearLayout quick = screen.findViewById(R.id.orders_filters);
        String[] titles = {"Все ▾", "В работе", "На проверке", "Готовые"};
        String[] statuses = {"Все", Statuses.WORK, Statuses.REVIEW, Statuses.DONE};
        for (int index = 0; index < titles.length; index++) {
            final int position = index;
            TextView chip = ui.button(titles[index], host.filter().equals(statuses[index]), () -> {
                if (position == 0) {
                    host.filters();
                } else {
                    host.filter(statuses[position]);
                    host.render();
                }
            });
            chip.setTextSize(13);
            chip.setMinHeight(ui.dp(42));
            chip.setPadding(ui.dp(16), ui.dp(8), ui.dp(16), ui.dp(8));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, -2);
            params.setMarginEnd(ui.dp(6));
            quick.addView(chip, params);
        }

        LinearLayout results = screen.findViewById(R.id.orders_results);
        Runnable update = () -> renderResults(results);
        search.addTextChangedListener(new SimpleTextWatcher(value -> {
            host.query(value);
            update.run();
        }));
        update.run();
    }

    private void renderResults(LinearLayout results) {
        results.removeAllViews();
        List<JSONObject> found = host.orders();
        if (!host.deadlineSort()) {
            found.sort(Comparator.comparingLong((JSONObject order) -> order.optLong("created")).reversed());
        }
        String query = host.query().toLowerCase(RU);
        for (JSONObject order : found) {
            if (!order.optString("title").toLowerCase(RU).contains(query)) continue;
            if (!"Все".equals(host.filter()) && !host.filter().equals(order.optString("status"))) continue;
            if (!"Все".equals(host.categoryFilter())
                    && !host.categoryFilter().equals(order.optString("category"))) continue;
            host.taskCard(results, order);
        }
        if (results.getChildCount() == 0) ui.note(results, "Заказы не найдены");
    }

    private interface TextSink {
        void accept(String value);
    }

    private static final class SimpleTextWatcher implements android.text.TextWatcher {
        private final TextSink sink;

        SimpleTextWatcher(TextSink sink) {
            this.sink = sink;
        }

        @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) {
        }

        @Override public void onTextChanged(CharSequence text, int start, int before, int count) {
            sink.accept(text.toString().trim());
        }

        @Override public void afterTextChanged(android.text.Editable text) {
        }
    }
}
