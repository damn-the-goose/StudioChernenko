package com.studiospace.app.domain;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AccountPolicyTest {
    @Test public void namesCannotBeBlank() {
        assertTrue(AccountPolicy.validName("Мария Петрова"));
        assertFalse(AccountPolicy.validName("   "));
        assertFalse(AccountPolicy.validName(null));
    }

    @Test public void emailsRequireDomainAndZone() {
        assertTrue(AccountPolicy.validEmail("admin@studio.demo"));
        assertTrue(AccountPolicy.validEmail("user.name+tag@example.ru"));
        assertFalse(AccountPolicy.validEmail("user@"));
        assertFalse(AccountPolicy.validEmail("user.example.ru"));
        assertFalse(AccountPolicy.validEmail("@example.ru"));
    }

    @Test public void passwordHasMinimumLength() {
        assertTrue(AccountPolicy.validPassword("Studio123"));
        assertFalse(AccountPolicy.validPassword("short"));
        assertFalse(AccountPolicy.validPassword(null));
    }
}
