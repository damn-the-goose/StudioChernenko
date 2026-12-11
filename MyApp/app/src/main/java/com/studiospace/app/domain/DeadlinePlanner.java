package com.studiospace.app.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Планирование напоминаний о дедлайнах. */
public final class DeadlinePlanner {
    private DeadlinePlanner() {}

    /** Заказ считается «горящим», если не завершён и дедлайн не позже порога. */
    public static boolean dueSoon(String status, LocalDate due, LocalDate today, int daysAhead) {
        if (due == null || OrderRules.terminal(status)) return false;
        return !due.isAfter(today.plusDays(daysAhead));
    }

    /** Сколько активных заказов попадает в окно напоминания. */
    public static int countDueSoon(Iterable<String> statuses, Iterable<LocalDate> dues,
                                   LocalDate today, int daysAhead) {
        int count = 0;
        java.util.Iterator<String> statusIterator = statuses.iterator();
        java.util.Iterator<LocalDate> dueIterator = dues.iterator();
        while (statusIterator.hasNext() && dueIterator.hasNext()) {
            if (dueSoon(statusIterator.next(), dueIterator.next(), today, daysAhead)) count++;
        }
        return count;
    }

    /** Текст уведомления: пустая строка, если напоминать не о чем. */
    public static String summary(int todayCount, int tomorrowCount) {
        List<String> parts = new ArrayList<>();
        if (todayCount > 0) parts.add("сегодня: " + todayCount);
        if (tomorrowCount > 0) parts.add("завтра: " + tomorrowCount);
        if (parts.isEmpty()) return "";
        return "Дедлайны — " + String.join(", ", parts) + ".";
    }
}
