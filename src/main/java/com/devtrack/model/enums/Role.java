package com.devtrack.model.enums;

/**
 * Application-wide user roles enforcing role-based access control.
 */
public enum Role {
    ADMIN("Admin / Project Manager"),
    DEVELOPER("Developer"),
    TESTER("Tester");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
