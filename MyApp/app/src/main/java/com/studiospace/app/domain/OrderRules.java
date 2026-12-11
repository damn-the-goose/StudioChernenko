package com.studiospace.app.domain;

import java.time.LocalDate;

/**
 * Бизнес-правила заказа. Класс не зависит от Android, поэтому покрывается обычными JUnit-тестами.
 */
public final class OrderRules {
    private OrderRules() {}

    public static boolean terminal(String status) {
        return Statuses.DONE.equals(status) || Statuses.CANCELLED.equals(status);
    }

    public static boolean overdue(String status, LocalDate due, LocalDate today) {
        return !terminal(status) && due != null && due.isBefore(today);
    }

    /** Видимость заказа в зависимости от роли и участия пользователя. */
    public static boolean visible(String role, String email, String client, String assignee, String status) {
        if (email == null) email = "";
        switch (role == null ? "" : role) {
            case Roles.ADMIN:
                return true;
            case Roles.CLIENT:
                return email.equals(client);
            case Roles.DESIGNER:
                return email.equals(assignee) || Statuses.QUEUE.equals(status);
            default:
                return false;
        }
    }

    public static boolean canCreateOrder(String role) {
        return Roles.ADMIN.equals(role) || Roles.CLIENT.equals(role);
    }

    public static boolean canEditOrder(String role, boolean terminal) {
        return Roles.ADMIN.equals(role) && !terminal;
    }

    public static boolean canManageTeam(String role) {
        return Roles.ADMIN.equals(role);
    }

    public static boolean canReview(String role) {
        return Roles.ADMIN.equals(role) || Roles.CLIENT.equals(role);
    }
}
