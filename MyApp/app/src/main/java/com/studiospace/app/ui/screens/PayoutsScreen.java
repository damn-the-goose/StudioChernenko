package com.studiospace.app.ui.screens;

import android.app.AlertDialog;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.studiospace.app.R;
import com.studiospace.app.data.StudioStore;
import com.studiospace.app.domain.Catalog;
import com.studiospace.app.domain.PayoutRules;
import com.studiospace.app.domain.Roles;
import com.studiospace.app.domain.Statuses;
import com.studiospace.app.ui.ScreenHost;
import com.studiospace.app.ui.UiKit;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Выплаты: руководитель отмечает оплату, дизайнер видит свой заработок. */
public final class PayoutsScreen {
    private final ScreenHost host;
    private final UiKit ui;

    public PayoutsScreen(ScreenHost host) {
        this.host = host;
        this.ui = host.ui();
    }

    public void show(LinearLayout content) {
        if (!host.admin() && !Roles.DESIGNER.equals(host.role())) {
            host.open("Главная");
            return;
        }
        ui.heading(content, "Выплаты");
        if (host.admin()) showAdmin(content); else showDesigner(content);
    }

    private void showAdmin(LinearLayout content) {
        addRules(content);
        List<DesignerPayout> payouts = collect(null);
        int unpaid = 0;
        int paid = 0;
        int tasks = 0;
        for (DesignerPayout payout : payouts) {
            unpaid += payout.unpaid;
            paid += payout.paid;
            tasks += payout.tasks.size();
        }
        addSummary(content, unpaid, paid, tasks);
        for (DesignerPayout payout : payouts) {
            addDesigner(content, payout, true);
        }
    }

    private void showDesigner(LinearLayout content) {
        DesignerPayout payout = collect(host.email()).isEmpty() ? null : collect(host.email()).get(0);
        if (payout == null) return;
        addRules(content);
        addSummary(content, payout.unpaid, payout.paid, payout.tasks.size());
        addDesigner(content, payout, false);
    }

    private void addRules(LinearLayout content) {
        LinearLayout card = ui.card(content, R.drawable.bg_card);
        ui.add(card, ui.label("Правила выплат", 14, ui.ink(), true), 4);
        ui.add(card, ui.label("Вовремя и принято — 100% · просрочка 1–3 дня — −10% · "
                + "существенная просрочка — −20%. «Другое» оценивает руководитель.", 12, ui.muted(), false), 0);
    }

    private void addSummary(LinearLayout content, int unpaid, int paid, int tasks) {
        LinearLayout card = ui.card(content, R.drawable.bg_card);
        ui.add(card, ui.label(format(unpaid), 28, ui.ink(), true), 2);
        ui.add(card, ui.label("к выплате за " + tasks + " задач", 13, ui.muted(), false), 6);
        ui.add(card, ui.label("выплачено: " + format(paid), 13, ui.accent(), true), 0);
    }

    private void addDesigner(LinearLayout content, DesignerPayout payout, boolean admin) {
        LinearLayout card = ui.card(content, R.drawable.bg_card);
        ui.add(card, ui.label(payout.name, 17, ui.ink(), true), 3);
        String meta = "к выплате: " + format(payout.unpaid) + "  ·  выплачено: " + format(payout.paid);
        ui.add(card, ui.label(meta, 13, ui.accent(), true), 8);
        if (payout.tasks.isEmpty()) {
            ui.add(card, ui.label("Пока нет завершённых задач", 13, ui.muted(), false), 0);
            return;
        }
        for (TaskPayout task : payout.tasks) {
            addTask(card, task, admin);
        }
    }

    private void addTask(LinearLayout card, TaskPayout task, boolean admin) {
        LinearLayout row = ui.column();
        ui.add(row, ui.label(task.title, 14, ui.ink(), true), 2);
        String detail = task.category + "  ·  " + format(task.base);
        if (task.delay > 0) {
            detail += "  →  " + format(task.amount) + "  (−" + PayoutRules.deductionPercent(task.delay) + "%)";
        } else {
            detail += "  ·  вовремя";
        }
        ui.add(row, ui.label(detail, 12, task.delay > 0 ? ui.danger() : ui.muted(), false), 0);

        if (task.paid) {
            ui.add(row, ui.label("Оплачено" + paidSuffix(task), 12, ui.done(), true), 4);
        } else if (admin) {
            TextView pay = ui.button("Выплатить " + format(task.amount), false,
                    () -> confirmPayment(task));
            pay.setTextSize(12);
            pay.setMinHeight(ui.dp(38));
            row.addView(pay, new LinearLayout.LayoutParams(-1, -2));
        } else {
            ui.add(row, ui.label("К выплате", 12, ui.overdue(), true), 4);
        }
        card.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    private void confirmPayment(TaskPayout task) {
        new AlertDialog.Builder(ui.context(), R.style.StudioDialog)
                .setTitle("Отметить выплату?")
                .setMessage(task.title + "\n" + format(task.amount) + " дизайнеру "
                        + nameForTask(task.order))
                .setPositiveButton("Выплачено", (dialog, which) -> {
                    StudioStore.put(task.order, "paid", true);
                    StudioStore.put(task.order, "paidAt", System.currentTimeMillis());
                    host.store().save();
                    host.render();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private String nameForTask(JSONObject order) {
        return host.name(order.optString("assignee"));
    }

    private String paidSuffix(TaskPayout task) {
        if (!task.order.has("paidAt")) return "";
        LocalDate date = Instant.ofEpochMilli(task.order.optLong("paidAt"))
                .atZone(ZoneId.systemDefault()).toLocalDate();
        return "  ·  " + date.format(java.time.format.DateTimeFormatter.ofPattern("d MMM",
                Locale.forLanguageTag("ru")));
    }

    private List<DesignerPayout> collect(String onlyEmail) {
        List<DesignerPayout> result = new ArrayList<>();
        for (int index = 0; index < host.store().users.length(); index++) {
            JSONObject person = host.store().users.optJSONObject(index);
            if (person == null || !Roles.DESIGNER.equals(person.optString("role"))) continue;
            String email = person.optString("email");
            if (onlyEmail != null && !onlyEmail.equals(email)) continue;
            result.add(calculate(person));
        }
        return result;
    }

    private DesignerPayout calculate(JSONObject person) {
        DesignerPayout payout = new DesignerPayout();
        payout.name = person.optString("name");
        String email = person.optString("email");
        JSONArray orders = host.store().orders;
        for (int index = 0; index < orders.length(); index++) {
            JSONObject order = orders.optJSONObject(index);
            if (order == null || !email.equals(order.optString("assignee"))) continue;
            if (!Statuses.DONE.equals(order.optString("status"))) continue;
            int base = order.optInt("price", Catalog.defaultPrice(order.optString("category")));
            LocalDate due = LocalDate.parse(order.optString("due"));
            LocalDate accepted = acceptedDate(order);
            int delay = PayoutRules.delayDays(due, accepted);
            int amount = PayoutRules.payout(base, delay);
            boolean paid = order.optBoolean("paid");
            payout.base += base;
            if (paid) payout.paid += amount; else payout.unpaid += amount;
            payout.tasks.add(new TaskPayout(order, order.optString("title"), order.optString("category"),
                    base, amount, delay, paid));
            if (delay > 0) payout.late++;
        }
        return payout;
    }

    private LocalDate acceptedDate(JSONObject order) {
        JSONArray history = StudioStore.array(order, "history");
        LocalDate accepted = null;
        for (int index = 0; index < history.length(); index++) {
            JSONObject event = history.optJSONObject(index);
            if (event == null || !"Работа принята".equals(event.optString("label"))) continue;
            accepted = Instant.ofEpochMilli(event.optLong("time"))
                    .atZone(ZoneId.systemDefault()).toLocalDate();
        }
        return accepted != null ? accepted : LocalDate.parse(order.optString("due"));
    }

    private String format(int amount) {
        return String.format(Locale.US, "%,d", amount).replace(',', ' ') + " ₽";
    }

    private static final class DesignerPayout {
        String name;
        int unpaid;
        int paid;
        int base;
        int late;
        final List<TaskPayout> tasks = new ArrayList<>();
    }

    private static final class TaskPayout {
        final JSONObject order;
        final String title;
        final String category;
        final int base;
        final int amount;
        final int delay;
        final boolean paid;

        TaskPayout(JSONObject order, String title, String category, int base, int amount, int delay, boolean paid) {
            this.order = order;
            this.title = title;
            this.category = category;
            this.base = base;
            this.amount = amount;
            this.delay = delay;
            this.paid = paid;
        }
    }
}
