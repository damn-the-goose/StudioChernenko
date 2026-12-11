package com.studiospace.app.domain;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Расчёт выплаты дизайнеру с учётом просрочки. */
public final class PayoutRules {
    public static final int LATE_MINOR_DAYS = 3;

    private PayoutRules() {}

    /** 0 — вовремя, 10 — просрочка до 3 дней, 20 — существенная просрочка. */
    public static int deductionPercent(int delayDays) {
        if (delayDays <= 0) return 0;
        if (delayDays <= LATE_MINOR_DAYS) return 10;
        return 20;
    }

    public static int payout(int price, int delayDays) {
        if (price <= 0) return 0;
        return price * (100 - deductionPercent(delayDays)) / 100;
    }

    public static int delayDays(LocalDate due, LocalDate accepted) {
        if (due == null || accepted == null) return 0;
        long days = ChronoUnit.DAYS.between(due, accepted);
        return days < 0 ? 0 : (int) days;
    }
}
