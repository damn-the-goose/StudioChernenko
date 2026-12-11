package com.studiospace.app.domain;

import java.security.SecureRandom;

/** Генерация временных паролей для новых заказчиков. */
public final class Passwords {
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private Passwords() {}

    public static String temporary() {
        StringBuilder value = new StringBuilder(10);
        for (int index = 0; index < 10; index++) {
            value.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return value.toString();
    }
}
