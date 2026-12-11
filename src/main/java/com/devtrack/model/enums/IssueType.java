package com.devtrack.model.enums;

/**
 * Classification of an issue item.
 */
public enum IssueType {
    BUG("Bug"),
    FEATURE("Feature"),
    TASK("Task");

    private final String displayName;

    IssueType(String displayName) {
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
