package com.studiospace.app.notify;

import android.content.Context;

import com.studiospace.app.data.StudioStore;
import com.studiospace.app.domain.DeadlinePlanner;
import com.studiospace.app.domain.OrderRules;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.LocalDate;

/** Общая логика проверки дедлайнов для будильника и запуска приложения. */
public final class ReminderChecker {
    private ReminderChecker() {}

    public static boolean run(Context context, boolean notify) {
        String email = context.getSharedPreferences("MainActivity", Context.MODE_PRIVATE)
                .getString("session", "");
        if (email.isEmpty()) return false;
        StudioStore store = new StudioStore(context);
        JSONObject user = StudioStore.find(store.users, "email", email);
        if (user == null || !user.optBoolean("reminders", true)) return false;

        LocalDate today = LocalDate.now();
        int todayCount = 0;
        int tomorrowCount = 0;
        JSONArray orders = store.orders;
        for (int index = 0; index < orders.length(); index++) {
            JSONObject order = orders.optJSONObject(index);
            if (order == null || !StudioStore.visible(order, user)) continue;
            if (OrderRules.terminal(order.optString("status"))) continue;
            try {
                LocalDate due = LocalDate.parse(order.optString("due"));
                if (due.equals(today)) todayCount++;
                else if (due.equals(today.plusDays(1))) tomorrowCount++;
            } catch (Exception ignored) {
                // некорректная дата не должна ломать напоминания
            }
        }
        String text = DeadlinePlanner.summary(todayCount, tomorrowCount);
        if (text.isEmpty()) return false;
        if (notify) ReminderScheduler.notify(context, "Дедлайны", text);
        return true;
    }
}
