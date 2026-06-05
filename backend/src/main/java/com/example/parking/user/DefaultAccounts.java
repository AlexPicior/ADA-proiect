package com.example.parking.user;

public final class DefaultAccounts {
    public static final String ADMIN_USERNAME = "admin";
    public static final String ADMIN_EMAIL = "admin@parking.local";
    public static final String ADMIN_ROLE = "ADMIN";

    public static final String USER_USERNAME = "user";
    public static final String USER_EMAIL = "user@parking.local";
    public static final String USER_ROLE = "USER";

    private DefaultAccounts() {
    }

    public static boolean isAllowedIdentity(String value) {
        if (value == null) {
            return false;
        }
        String normalized = value.trim().toLowerCase();
        return ADMIN_USERNAME.equals(normalized)
                || ADMIN_EMAIL.equals(normalized)
                || USER_USERNAME.equals(normalized)
                || USER_EMAIL.equals(normalized);
    }

    public static boolean isManagedEmail(String email) {
        if (email == null) {
            return false;
        }
        String normalized = email.trim().toLowerCase();
        return ADMIN_EMAIL.equals(normalized) || USER_EMAIL.equals(normalized);
    }

    public static String resolveEmail(String identity) {
        String normalized = identity.trim().toLowerCase();
        if (ADMIN_USERNAME.equals(normalized) || ADMIN_EMAIL.equals(normalized)) {
            return ADMIN_EMAIL;
        }
        if (USER_USERNAME.equals(normalized) || USER_EMAIL.equals(normalized)) {
            return USER_EMAIL;
        }
        return "";
    }
}