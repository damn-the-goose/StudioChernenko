package com.studiospace.app.domain;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class OrderRulesTest {
    @Test public void terminalStatuses() {
        assertTrue(OrderRules.terminal(Statuses.DONE));
        assertTrue(OrderRules.terminal(Statuses.CANCELLED));
        assertFalse(OrderRules.terminal(Statuses.WORK));
    }

    @Test public void overdueOnlyForActiveOrders() {
        java.time.LocalDate today = java.time.LocalDate.of(2026, 12, 9);
        assertTrue(OrderRules.overdue(Statuses.WORK, today.minusDays(1), today));
        assertFalse(OrderRules.overdue(Statuses.WORK, today, today));
        assertFalse(OrderRules.overdue(Statuses.DONE, today.minusDays(5), today));
    }

    @Test public void adminSeesEveryOrder() {
        assertTrue(OrderRules.visible(Roles.ADMIN, "admin", "client", "designer", Statuses.WORK));
    }

    @Test public void clientSeesOwnOrders() {
        assertTrue(OrderRules.visible(Roles.CLIENT, "client", "client", "designer", Statuses.WORK));
        assertFalse(OrderRules.visible(Roles.CLIENT, "client", "other", "designer", Statuses.WORK));
    }

    @Test public void designerSeesAssignedAndQueue() {
        assertTrue(OrderRules.visible(Roles.DESIGNER, "designer", "client", "designer", Statuses.WORK));
        assertTrue(OrderRules.visible(Roles.DESIGNER, "other", "client", "designer", Statuses.QUEUE));
        assertFalse(OrderRules.visible(Roles.DESIGNER, "designer", "client", "other", Statuses.WORK));
    }

    @Test public void createAndEditPermissions() {
        assertTrue(OrderRules.canCreateOrder(Roles.ADMIN));
        assertTrue(OrderRules.canCreateOrder(Roles.CLIENT));
        assertFalse(OrderRules.canCreateOrder(Roles.DESIGNER));
        assertTrue(OrderRules.canEditOrder(Roles.ADMIN, false));
        assertFalse(OrderRules.canEditOrder(Roles.ADMIN, true));
    }

    @Test public void teamManagementIsAdminOnly() {
        assertTrue(OrderRules.canManageTeam(Roles.ADMIN));
        assertFalse(OrderRules.canManageTeam(Roles.DESIGNER));
        assertFalse(OrderRules.canManageTeam(Roles.CLIENT));
    }
}
