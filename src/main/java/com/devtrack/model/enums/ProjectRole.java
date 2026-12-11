package com.devtrack.model.enums;

/**
 * Role assigned to a member within a specific project.
 */
public enum ProjectRole {
    MANAGER("Manager"),
    DEVELOPER("Developer"),
    TESTER("Tester");

    private final String displayName;

    ProjectRole(String displayName) {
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
