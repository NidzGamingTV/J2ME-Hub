package com.trg.j2mehub.data;

public final class AccountProfileRules {
    private AccountProfileRules() { }

    public static String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    public static boolean isValid(String displayName, String gameTitle) {
        return !normalize(displayName).isEmpty() && !normalize(gameTitle).isEmpty();
    }
}
