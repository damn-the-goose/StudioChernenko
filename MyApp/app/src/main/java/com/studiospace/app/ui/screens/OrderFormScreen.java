package com.studiospace.app.ui.screens;

import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import com.studiospace.app.R;
import com.studiospace.app.data.StudioStore;
import com.studiospace.app.domain.Catalog;
import com.studiospace.app.domain.OrderRules;
import com.studiospace.app.ui.ScreenHost;
import com.studiospace.app.ui.UiKit;

import org.json.JSONObject;

import java.time.LocalDate;

import static com.studiospace.app.data.StudioStore.put;

/** Создание и редактирование заказа. */
public final class OrderFormScreen {
    private final ScreenHost host;
    private final UiKit ui;

    public OrderFormScreen(ScreenHost host) {
        this.host = host;
        this.ui = host.ui();
    }

    public void show(LinearLayout content) {
        JSONObject editing = StudioStore.find(host.store().orders, "id", host.selectedOrder());
        if (!OrderRules.canCreateOrder(host.role())
                || (editing != null && !OrderRules.canEditOrder(host.role(), host.terminal(editing)))) {
            host.open("Задачи");
            return;
        }
        View screen = ui.inflate(R.layout.screen_order_form);
        ui.add(content, screen, 0);
        UiKit.text(screen, R.id.order_form_title,
                editing == null ? "Создать заказ" : "Редактировать заказ");

        EditText title = screen.findViewById(R.id.order_name);
        Spinner category = screen.findViewById(R.id.order_category);
        EditText description = screen.findViewById(R.id.order_description);
        EditText outcome = screen.findViewById(R.id.order_outcome);
        Spinner priority = screen.findViewById(R.id.order_priority);
        if (editing != null) {
            title.setText(editing.optString("title"));
            description.setText(editing.optString("description"));
            outcome.setText(editing.optString("outcome"));
        }
        host.configureSpinner(category, Catalog.CATEGORIES,
                editing == null ? Catalog.CATEGORIES[0] : editing.optString("category"));
        host.configureSpinner(priority, Catalog.PRIORITIES,
                editing == null ? Catalog.PRIORITIES[1] : editing.optString("priority"));

        EditText price = screen.findViewById(R.id.order_price);
        android.view.View priceLabel = screen.findViewById(R.id.order_price_label);
        if (!host.admin()) {
            price.setVisibility(android.view.View.GONE);
            priceLabel.setVisibility(android.view.View.GONE);
        } else {
            int amount = editing == null ? Catalog.defaultPrice(category.getSelectedItem().toString())
                    : editing.optInt("price", 0);
            price.setText(String.valueOf(amount));
        }

        LocalDate[] due = {editing == null ? LocalDate.now().plusDays(1) : LocalDate.parse(editing.optString("due"))};
        showDue(screen, due[0]);
        screen.findViewById(R.id.order_due).setOnClickListener(v -> host.chooseDate(due[0], date -> {
            due[0] = date;
            showDue(screen, date);
        }));

        UiKit.text(screen, R.id.order_save, editing == null ? "Создать заказ" : "Сохранить");
        screen.findViewById(R.id.order_save).setOnClickListener(v -> save(editing, title, category,
                description, outcome, priority, price, due[0]));
    }

    private void showDue(View screen, LocalDate date) {
        TextView view = screen.findViewById(R.id.order_due);
        view.setText("Дедлайн  ·  " + date.format(java.time.format.DateTimeFormatter
                .ofPattern("d MMM", java.util.Locale.forLanguageTag("ru"))));
    }

    private void save(JSONObject editing, EditText title, Spinner category, EditText description,
                      EditText outcome, Spinner priority, EditText price, LocalDate due) {
        if (UiKit.value(title).isEmpty()) {
            title.setError("Укажите название");
            return;
        }
        if (UiKit.value(description).isEmpty()) {
            description.setError("Добавьте описание");
            return;
        }
        int amount = 0;
        try {
            amount = Integer.parseInt(UiKit.value(price));
        } catch (NumberFormatException ignored) {
            // для заказчика поле скрыто и цена остаётся базовой
        }
        JSONObject order = editing;
        if (order == null) {
            order = host.store().newOrder(UiKit.value(title), category.getSelectedItem().toString(),
                    UiKit.value(description), due.toString(), priority.getSelectedItem().toString(), host.email());
        } else {
            put(order, "title", UiKit.value(title));
            put(order, "description", UiKit.value(description));
            put(order, "category", category.getSelectedItem().toString());
            put(order, "priority", priority.getSelectedItem().toString());
            put(order, "due", due.toString());
            host.store().record(order, host.email(), "Параметры заказа обновлены");
        }
        if (host.admin() && amount > 0) put(order, "price", amount);
        put(order, "outcome", UiKit.value(outcome));
        host.store().save();
        host.task(order);
    }
}
