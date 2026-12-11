package com.studiospace.app.ui.screens;

import android.widget.LinearLayout;
import android.widget.ProgressBar;

import com.studiospace.app.R;
import com.studiospace.app.data.StudioStore;
import com.studiospace.app.domain.Catalog;
import com.studiospace.app.domain.PayoutRules;
import com.studiospace.app.domain.Roles;
import com.studiospace.app.domain.Statuses;
import com.studiospace.app.ui.ScreenHost;
import com.studiospace.app.ui.UiKit;

import org.json.JSONObject;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Аналитика: сводка по заказам и загрузка дизайнеров. */
public final class AnalyticsScreen {
    private static final Locale RU = Locale.forLanguageTag("ru");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM", RU);
    private final ScreenHost host;
    private final UiKit ui;

    public AnalyticsScreen(ScreenHost host) {
        this.host = host;
        this.ui = host.ui();
    }

    public void show(LinearLayout content) {
        if (!host.admin()) {
            host.open("Главная");
            return;
        }
        ui.heading(content, "Аналитика студии");
        List<JSONObject> orders = host.orders();
        host.metricRow("Всего заказов", orders.size(), "Завершено", count(orders, Statuses.DONE));
        host.metricRow("Просрочено", orders.stream().filter(host::overdue).count(),
                "Отменено", count(orders, Statuses.CANCELLED));

        ui.section(content, "Финансы");
        int portfolio = 0;
        int paid = 0;
        for (JSONObject order : orders) {
            portfolio += price(order);
            if (Statuses.DONE.equals(order.optString("status"))) paid += payout(order);
        }
        LinearLayout money = ui.card(content, R.drawable.bg_card);
        ui.add(money, ui.label(money(portfolio), 22, ui.ink(), true), 4);
        ui.add(money, ui.label("портфель заказов", 12, ui.muted(), false), 6);
        ui.add(money, ui.label("Средний чек: " + money(orders.isEmpty() ? 0 : portfolio / orders.size())
                + "  ·  выплачено: " + money(paid), 12, ui.muted(), false), 0);

        ui.section(content, "Категории");
        for (String category : Catalog.CATEGORIES) {
            long count = orders.stream().filter(order -> category.equals(order.optString("category"))).count();
            if (count == 0) continue;
            int sum = orders.stream().filter(order -> category.equals(order.optString("category")))
                    .mapToInt(this::price).sum();
            LinearLayout block = ui.card(content, R.drawable.bg_card);
            ui.add(block, ui.label(category + "  ·  " + count + "  ·  " + money(sum), 14, ui.ink(), true), 6);
            ProgressBar bar = new ProgressBar(content.getContext(), null, android.R.attr.progressBarStyleHorizontal);
            bar.setMax(Math.max(1, portfolio));
            bar.setProgress(sum);
            bar.setProgressTintList(android.content.res.ColorStateList.valueOf(ui.accent()));
            bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    content.getContext().getColor(R.color.soft)));
            ui.add(block, bar, 0);
        }

        ui.section(content, "Заказы за последние 7 дней");
        LocalDate today = LocalDate.now();
        for (int offset = 6; offset >= 0; offset--) {
            LocalDate date = today.minusDays(offset);
            long total = orders.stream().filter(order ->
                    Instant.ofEpochMilli(order.optLong("created"))
                            .atZone(ZoneId.systemDefault()).toLocalDate().equals(date)).count();
            LinearLayout block = ui.card(content, R.drawable.bg_card);
            ui.add(block, ui.label(date.format(DATE) + "  ·  " + total, 14, ui.ink(), true), 6);
            ProgressBar bar = new ProgressBar(content.getContext(), null,
                    android.R.attr.progressBarStyleHorizontal);
            bar.setMax(Math.max(1, orders.size()));
            bar.setProgress((int) total);
            bar.setProgressTintList(android.content.res.ColorStateList.valueOf(ui.accent()));
            bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    content.getContext().getColor(R.color.soft)));
            ui.add(block, bar, 0);
        }

        ui.section(content, "Загрузка дизайнеров");
        for (int index = 0; index < host.store().users.length(); index++) {
            JSONObject person = host.store().users.optJSONObject(index);
            if (person == null || !Roles.DESIGNER.equals(person.optString("role"))) continue;
            String address = person.optString("email");
            long finished = orders.stream().filter(order ->
                    Statuses.DONE.equals(order.optString("status"))
                            && address.equals(order.optString("assignee"))).count();
            String deadline = host.nearestDeadline(address);
            String line = person.optString("name")
                    + "  ·  в работе: " + host.workload(address)
                    + "  ·  сложных: " + host.complexCount(address)
                    + "  ·  завершено: " + finished;
            if (!deadline.isEmpty()) line += "  ·  до " + LocalDate.parse(deadline).format(DATE);
            ui.note(content, line);
        }
    }

    private int price(JSONObject order) {
        return order.optInt("price", Catalog.defaultPrice(order.optString("category")));
    }

    private int payout(JSONObject order) {
        int base = price(order);
        LocalDate due = LocalDate.parse(order.optString("due"));
        LocalDate accepted = acceptedDate(order);
        return PayoutRules.payout(base, PayoutRules.delayDays(due, accepted));
    }

    private LocalDate acceptedDate(JSONObject order) {
        org.json.JSONArray history = StudioStore.array(order, "history");
        LocalDate accepted = null;
        for (int index = 0; index < history.length(); index++) {
            JSONObject event = history.optJSONObject(index);
            if (event == null || !"Работа принята".equals(event.optString("label"))) continue;
            accepted = Instant.ofEpochMilli(event.optLong("time"))
                    .atZone(ZoneId.systemDefault()).toLocalDate();
        }
        return accepted != null ? accepted : LocalDate.parse(order.optString("due"));
    }

    private String money(int amount) {
        return String.format(Locale.US, "%,d", amount).replace(',', ' ') + " ₽";
    }

    private long count(List<JSONObject> orders, String status) {
        return orders.stream().filter(order -> status.equals(order.optString("status"))).count();
    }
}
