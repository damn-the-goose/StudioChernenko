package com.studiospace.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PayoutRulesTest {
    @Test public void onTimePaysFullPrice() {
        assertEquals(0, PayoutRules.deductionPercent(0));
        assertEquals(1200, PayoutRules.payout(1200, 0));
    }

    @Test public void minorDelayTakesTenPercent() {
        assertEquals(10, PayoutRules.deductionPercent(1));
        assertEquals(10, PayoutRules.deductionPercent(3));
        assertEquals(1080, PayoutRules.payout(1200, 3));
    }

    @Test public void significantDelayTakesTwentyPercent() {
        assertEquals(20, PayoutRules.deductionPercent(4));
        assertEquals(960, PayoutRules.payout(1200, 10));
    }

    @Test public void delayIsCountedOnlyWhenLate() {
        java.time.LocalDate due = java.time.LocalDate.of(2026, 12, 10);
        assertEquals(0, PayoutRules.delayDays(due, due));
        assertEquals(2, PayoutRules.delayDays(due, due.plusDays(2)));
        assertEquals(0, PayoutRules.delayDays(due, due.minusDays(1)));
    }

    @Test public void unknownPriceIsZero() {
        assertEquals(0, PayoutRules.payout(0, 0));
        assertTrue(PayoutRules.payout(500, 0) > 0);
    }
}
