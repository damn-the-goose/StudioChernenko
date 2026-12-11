package com.studiospace.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.Arrays;

import org.junit.Test;

public class DeadlinePlannerTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 9);

    @Test public void activeOrdersInsideWindowNeedReminder() {
        assertTrue(DeadlinePlanner.dueSoon(Statuses.WORK, TODAY, TODAY, 1));
        assertTrue(DeadlinePlanner.dueSoon(Statuses.WORK, TODAY.plusDays(1), TODAY, 1));
        assertFalse(DeadlinePlanner.dueSoon(Statuses.WORK, TODAY.plusDays(2), TODAY, 1));
        assertFalse(DeadlinePlanner.dueSoon(Statuses.DONE, TODAY, TODAY, 1));
    }

    @Test public void countsOnlyActiveOrders() {
        int count = DeadlinePlanner.countDueSoon(
                Arrays.asList(Statuses.WORK, Statuses.DONE, Statuses.REVIEW),
                Arrays.asList(TODAY, TODAY, TODAY.plusDays(3)),
                TODAY, 1);
        assertEquals(1, count);
    }

    @Test public void summaryMentionsDaysWithDeadlines() {
        assertTrue(DeadlinePlanner.summary(0, 0).isEmpty());
        assertTrue(DeadlinePlanner.summary(2, 0).contains("сегодня: 2"));
        assertTrue(DeadlinePlanner.summary(1, 3).contains("завтра: 3"));
    }
}
