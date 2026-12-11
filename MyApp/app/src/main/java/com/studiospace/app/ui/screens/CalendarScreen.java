package com.studiospace.app.ui.screens;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.studiospace.app.R;
import com.studiospace.app.domain.Roles;
import com.studiospace.app.ui.ScreenHost;
import com.studiospace.app.ui.UiKit;

import org.json.JSONObject;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Календарь: режимы месяц/неделя/день и задачи выбранной даты. */
public final class CalendarScreen {
    private static final Locale RU = Locale.forLanguageTag("ru");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM", RU);
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("LLLL yyyy", RU);
    private static final DateTimeFormatter FULL_DATE = DateTimeFormatter.ofPattern("d MMMM, EEEE", RU);

    private final ScreenHost host;
    private final UiKit ui;

    public CalendarScreen(ScreenHost host) {
        this.host = host;
        this.ui = host.ui();
    }

    public void show(LinearLayout content) {
        ui.heading(content, "Календарь");
        addModeSwitcher(content);
        LinearLayout panel = ui.card(content, R.drawable.bg_card_sheet);
        addMonthControls(panel);

        List<JSONObject> orders = host.orders();
        orders.removeIf(order -> (Roles.DESIGNER.equals(host.role()) || host.calendarMine())
                && !host.assigned(order));
        if (host.overdueOnly()) orders.removeIf(order -> !host.overdue(order));

        int rows = host.calendarMode() == 0 ? 6 : host.calendarMode() == 1 ? 1 : 0;
        if (rows > 0) addWeekdays(panel);
        addDays(panel, orders, rows);

        if (host.admin()) {
            ui.check(content, "Только мои задачи", host.calendarMine(),
                    checked -> { host.calendarMine(checked); host.render(); });
        }
        ui.check(content, "Только просроченные", host.overdueOnly(),
                checked -> { host.overdueOnly(checked); host.render(); });

        ui.section(content, host.day().format(FULL_DATE));
        orders.removeIf(order -> !host.day().toString().equals(order.optString("due")));
        if (orders.isEmpty()) ui.note(content, "На эту дату задач нет");
        for (JSONObject order : orders) host.taskCard(content, order);
    }

    private void addModeSwitcher(LinearLayout content) {
        LinearLayout modes = ui.row();
        modes.setBackgroundResource(R.drawable.bg_segment);
        modes.setPadding(ui.dp(4), ui.dp(4), ui.dp(4), ui.dp(4));
        String[] labels = {"Месяц", "Неделя", "День"};
        for (int index = 0; index < labels.length; index++) {
            final int mode = index;
            ui.weight(modes, ui.segment(labels[index], index == host.calendarMode(), () -> {
                host.calendarMode(mode);
                host.render();
            }));
        }
        ui.add(content, modes, 12);
    }

    private void addMonthControls(LinearLayout panel) {
        LinearLayout controls = ui.row();
        controls.addView(ui.iconButton(R.drawable.ic_back, () -> move(-1)));
        TextView title = ui.label(monthLabel(host.day()), 17, ui.ink(), true);
        title.setGravity(Gravity.CENTER);
        ui.weight(controls, title);
        controls.addView(ui.iconButton(R.drawable.ic_forward, () -> move(1)));
        ui.add(panel, controls, 12);
    }

    private void addWeekdays(LinearLayout panel) {
        LinearLayout weekdays = ui.row();
        for (String name : new String[]{"Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"}) {
            TextView cell = ui.label(name, 12, ui.muted(), true);
            cell.setGravity(Gravity.CENTER);
            ui.weight(weekdays, cell);
        }
        ui.add(panel, weekdays, 4);
    }

    private void addDays(LinearLayout panel, List<JSONObject> orders, int rows) {
        LocalDate begin = host.calendarMode() == 0 ? host.day().withDayOfMonth(1) : host.day();
        begin = begin.minusDays(begin.getDayOfWeek().getValue() - 1);
        LocalDate today = LocalDate.now();
        for (int week = 0; week < rows; week++) {
            LinearLayout line = ui.row();
            for (int column = 0; column < 7; column++) {
                LocalDate date = begin.plusDays(week * 7L + column);
                boolean selected = date.equals(host.day());
                boolean marked = orders.stream().anyMatch(order -> date.toString().equals(order.optString("due")));
                line.addView(calendarCell(date, selected, marked, today), new LinearLayout.LayoutParams(0, -2, 1f));
            }
            ui.add(panel, line, 1);
        }
    }

    private LinearLayout calendarCell(LocalDate date, boolean selected, boolean marked, LocalDate today) {
        LinearLayout cell = new LinearLayout(ui.context());
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);
        cell.setMinimumHeight(ui.dp(46));
        cell.setBackgroundResource(selected ? R.drawable.bg_primary_ripple : R.drawable.bg_row_ripple);
        cell.setClickable(true);
        cell.setFocusable(true);
        cell.setContentDescription(date.format(DATE) + (marked ? ", есть задачи" : ""));
        cell.setOnClickListener(v -> {
            host.day(date);
            host.render();
        });

        int tint = selected ? Color.WHITE : date.getMonth() != host.day().getMonth() ? ui.muted() : ui.ink();
        TextView number = ui.label(String.valueOf(date.getDayOfMonth()), 13, tint, selected);
        number.setGravity(Gravity.CENTER);
        cell.addView(number);

        if (marked) {
            View dot = new View(ui.context());
            dot.setBackgroundResource(R.drawable.bg_dot);
            dot.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    selected ? Color.WHITE : urgencyColor(date, today)));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ui.dp(6), ui.dp(6));
            params.topMargin = ui.dp(3);
            cell.addView(dot, params);
        }
        return cell;
    }

    private int urgencyColor(LocalDate due, LocalDate today) {
        if (due.isBefore(today)) return ui.context().getColor(R.color.danger);
        if (due.equals(today)) return ui.context().getColor(R.color.overdue);
        if (due.isBefore(today.plusDays(4))) return ui.context().getColor(R.color.accent_bright);
        return ui.context().getColor(R.color.muted);
    }

    private void move(int delta) {
        LocalDate date = host.day();
        host.day(host.calendarMode() == 0 ? date.plusMonths(delta)
                : host.calendarMode() == 1 ? date.plusWeeks(delta) : date.plusDays(delta));
        host.render();
    }

    private static String monthLabel(LocalDate date) {
        String value = date.format(MONTH);
        return value.substring(0, 1).toUpperCase(RU) + value.substring(1);
    }
}
