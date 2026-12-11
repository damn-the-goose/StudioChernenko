package com.studiospace.app.ui.screens;

import android.view.View;
import android.widget.LinearLayout;

import com.studiospace.app.R;
import com.studiospace.app.domain.Statuses;
import com.studiospace.app.ui.ScreenHost;
import com.studiospace.app.ui.UiKit;

import org.json.JSONObject;

import java.util.List;

/** Главный экран: приветствие, метрики и последние задачи. */
public final class DashboardScreen {
    private final ScreenHost host;
    private final UiKit ui;

    public DashboardScreen(ScreenHost host) {
        this.host = host;
        this.ui = host.ui();
    }

    public void show(LinearLayout content) {
        View header = ui.inflate(R.layout.header_dashboard);
        UiKit.text(header, R.id.dashboard_title, "Привет, " + firstName(host.name(host.email())) + "!");
        UiKit.text(header, R.id.dashboard_role, host.role());
        View bell = header.findViewById(R.id.dashboard_notifications);
        bell.setOnClickListener(v -> host.open("Уведомления"));
        bell.setFocusable(true);
        ui.add(content, header, 18);

        List<JSONObject> orders = host.orders();
        host.metricRow("Всего заказов", orders.size(), "В работе", count(orders, Statuses.WORK));
        host.metricRow("Горит дедлайн", orders.stream().filter(host::overdue).count(),
                "Готово", count(orders, Statuses.DONE));
        if (host.admin()) {
            host.metricRow("Без исполнителя", count(orders, Statuses.NEW) + count(orders, Statuses.QUEUE),
                    "На проверке", count(orders, Statuses.REVIEW));
            ui.link(content, "Аналитика студии  →", () -> host.open("Аналитика"));
        }

        ui.sectionRow(content, host.client() ? "Мои активные заказы" : "Мои задачи",
                "Все  →", () -> host.open("Задачи"));
        int shown = 0;
        for (JSONObject order : orders) {
            if (host.terminal(order) || !(host.admin() || host.client() || host.assigned(order))) continue;
            host.taskCard(content, order);
            if (++shown == 4) break;
        }
        if (shown == 0) ui.note(content, "Активных задач пока нет");
    }

    private long count(List<JSONObject> orders, String status) {
        return orders.stream().filter(order -> status.equals(order.optString("status"))).count();
    }

    private String firstName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) return "";
        return fullName.trim().split(" ")[0];
    }
}
