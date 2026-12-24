package com.trg.j2mehub.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class AccountProfileRulesTest {
    @Test
    public void validProfileRequiresAccountNameAndGameTitle() {
        assertTrue(AccountProfileRules.isValid("Account 01", "Java ME Game"));
        assertFalse(AccountProfileRules.isValid("", "Java ME Game"));
        assertFalse(AccountProfileRules.isValid("Account 01", "   "));
    }

    @Test
    public void normalizeTrimsWhitespaceAndHandlesNull() {
        assertEquals("Account 01", AccountProfileRules.normalize("  Account 01  "));
        assertEquals("", AccountProfileRules.normalize(null));
    }
}
