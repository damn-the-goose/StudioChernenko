package com.studiospace.app.domain;

import java.time.LocalDate;

/** Правила валидации аккаунта (без Android API — тестируется на JVM). */
public final class AccountPolicy {
    private static final String EMAIL =
            "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
    public static final int MIN_PASSWORD = 8;

    private AccountPolicy() {}

    public static boolean validName(String name) {
        return name != null && !name.trim().isEmpty();
    }

    public static boolean validEmail(String email) {
        return email != null && email.matches(EMAIL);
    }

    public static boolean validPassword(String password) {
        return password != null && password.length() >= MIN_PASSWORD;
    }
}
