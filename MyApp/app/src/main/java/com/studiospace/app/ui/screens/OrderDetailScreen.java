package com.studiospace.app.ui.screens;

import android.app.AlertDialog;
import android.view.View;
import android.widget.LinearLayout;

import com.studiospace.app.R;
import com.studiospace.app.data.StudioStore;
import com.studiospace.app.domain.Statuses;
import com.studiospace.app.ui.ScreenHost;
import com.studiospace.app.ui.UiKit;

import org.json.JSONObject;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Карточка заказа: материалы, комментарии, история и действия по статусу. */
public final class OrderDetailScreen {
    private static final Locale RU = Locale.forLanguageTag("ru");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM", RU);

    private final ScreenHost host;
    private final UiKit ui;

    public OrderDetailScreen(ScreenHost host) {
        this.host = host;
        this.ui = host.ui();
    }

    public void show(LinearLayout content) {
        JSONObject order = StudioStore.find(host.store().orders, "id", host.selectedOrder());
        if (!host.current(order)) {
            host.open("Задачи");
            return;
        }
        String status = order.optString("status");
        boolean member = host.admin() || host.assigned(order) || host.owner(order);
        addHeader(content, order, status, member);
        addMaterials(content, order, member);

        ui.section(content, "Комментарии");
        List<JSONObject> comments = host.entries(StudioStore.array(order, "comments"));
        int shown = 0;
        for (JSONObject comment : comments) {
            if (comment.optBoolean("internal") && (host.client() || !member)) continue;
            LinearLayout card = ui.card(content, R.drawable.bg_card);
            String actor = host.name(comment.optString("actor"))
                    + (comment.optBoolean("internal") ? "  ·  Команда" : "");
            ui.add(card, ui.label(actor, 13, ui.accent(), true), 5);
            ui.add(card, ui.label(comment.optString("text"), 14, ui.ink(), false), 0);
            shown++;
        }
        if (shown == 0) ui.note(content, "Комментариев пока нет");
        if (member && !host.terminal(order)) {
            ui.action(content, "Добавить комментарий", false, () -> host.comment(order, null));
        }
        addHistory(content, order, member);
        if (host.terminal(order)) return;
        addActions(content, order, status, member);
    }

    private void addHeader(LinearLayout content, JSONObject order, String status, boolean member) {
        View header = ui.inflate(R.layout.header_order);
        UiKit.text(header, R.id.details_title, order.optString("title"));
        UiKit.text(header, R.id.details_status,
                status + (host.overdue(order) ? "  ·  Просрочен" : ""));
        UiKit.text(header, R.id.details_due,
                "Дедлайн " + LocalDate.parse(order.optString("due")).format(DATE)
                        + "  ·  " + order.optString("category"));
        UiKit.text(header, R.id.details_assignment,
                "Приоритет: " + order.optString("priority")
                        + "\nИсполнитель: " + host.name(order.optString("assignee"))
                        + (order.optBoolean("complex") ? "\nСложность: сложная" : ""));
        ui.add(content, header, 0);

        ui.section(content, "Описание");
        ui.note(content, order.optString("description"));
        String outcome = order.optString("outcome");
        if (!outcome.isEmpty()) ui.note(content, "Желаемый результат: " + outcome);
    }

    private void addMaterials(LinearLayout content, JSONObject order, boolean member) {
        ui.section(content, "Материалы");
        List<JSONObject> files = host.entries(StudioStore.array(order, "files"));
        if (files.isEmpty()) ui.note(content, "Файлы пока не прикреплены");
        for (JSONObject file : files) {
            ui.action(content, "↗  " + file.optString("name"), false, () -> host.viewFile(file));
        }
        if (member && !host.terminal(order)) {
            ui.action(content, "Прикрепить файл", false, () -> host.pickFile(order));
        }
    }

    private void addHistory(LinearLayout content, JSONObject order, boolean member) {
        if (!member) return;
        ui.section(content, "История заказа");
        for (JSONObject event : host.entries(StudioStore.array(order, "history"))) {
            if (host.client() && event.optBoolean("internal")) continue;
            ui.note(content, "•  " + event.optString("label") + "  ·  " + host.timestamp(event));
        }
    }

    private void addActions(LinearLayout content, JSONObject order, String status, boolean member) {
        ui.section(content, "Действия");
        if (host.admin()) {
            ui.action(content, "Редактировать заказ", false, () -> host.open("Форма"));
            if (!Statuses.REVIEW.equals(status)) {
                ui.action(content, "Назначить дизайнера", true, () -> host.selectDesigner(order, false));
            }
            if (Statuses.NEW.equals(status)
                    || (order.optString("assignee").isEmpty() && !Statuses.QUEUE.equals(status))) {
                ui.action(content, "Открыть для команды", false,
                        () -> host.transition(order, Statuses.QUEUE, "", "Заказ открыт для команды"));
            }
            if (!order.optString("assignee").isEmpty() && !Statuses.REVIEW.equals(status)) {
                ui.action(content, "Снять исполнителя", false,
                        () -> host.transition(order, Statuses.QUEUE, "", "Исполнитель снят"));
            }
            ui.action(content, "Отменить заказ", false, () -> confirmCancel(content, order));
        }
        if (host.owner(order) && (Statuses.NEW.equals(status) || Statuses.QUEUE.equals(status))) {
            ui.action(content, "Предложить дизайнеру", false, () -> host.selectDesigner(order, true));
        }
        if (!host.client() && Statuses.QUEUE.equals(status)) {
            ui.action(content, "Взять задачу", true,
                    () -> host.transition(order, Statuses.WORK, host.email(), "Дизайнер взял задачу"));
        }
        if (host.assigned(order) && Statuses.OFFER.equals(status)) {
            ui.action(content, "Принять предложение", true,
                    () -> host.transition(order, Statuses.WORK, host.email(), "Предложение принято"));
            ui.action(content, "Отклонить предложение", false,
                    () -> host.transition(order, Statuses.QUEUE, "", "Предложение отклонено, заказ возвращён в очередь"));
        }
        if (host.assigned(order) && (Statuses.WORK.equals(status) || Statuses.REVISIONS.equals(status))) {
            boolean complex = order.optBoolean("complex");
            ui.action(content, complex ? "Снять отметку «сложная»" : "Отметить как сложную", false, () -> {
                StudioStore.put(order, "complex", !complex);
                host.store().save();
                host.render();
            });
            ui.action(content, "Отправить на проверку", true, () -> sendToReview(order));
        }
        if (Statuses.REVIEW.equals(status) && (host.owner(order) || host.admin())) {
            ui.action(content, "Принять работу", true,
                    () -> host.transition(order, Statuses.DONE, order.optString("assignee"), "Работа принята"));
            ui.action(content, "Запросить правки", false, () -> host.comment(order, Statuses.REVISIONS));
        }
        if (!host.admin() && member) {
            ui.action(content, "Запросить перенос срока", false, () -> host.comment(order, "Перенос"));
        }
    }

    private void confirmCancel(LinearLayout content, JSONObject order) {
        new AlertDialog.Builder(content.getContext(), R.style.StudioDialog)
                .setTitle("Отменить этот заказ?")
                .setPositiveButton("Отменить заказ", (dialog, which) -> host.transition(order,
                        Statuses.CANCELLED, order.optString("assignee"), "Заказ отменён"))
                .setNegativeButton("Вернуться", null)
                .show();
    }

    private void sendToReview(JSONObject order) {
        boolean attached = host.entries(StudioStore.array(order, "files")).stream()
                .anyMatch(file -> host.email().equals(file.optString("actor")));
        if (!attached) {
            host.toast("Сначала прикрепите файл с результатом");
            return;
        }
        host.comment(order, Statuses.REVIEW);
    }
}
