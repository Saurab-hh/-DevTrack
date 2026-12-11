package com.devtrack.model.enums;

/**
 * Workflow lifecycle status of an issue.
 */
public enum IssueStatus {
    OPEN("Open"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved"),
    CLOSED("Closed"),
    REOPENED("Reopened");

    private final String displayName;

    IssueStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isTerminalOrResolved() {
        return this == RESOLVED || this == CLOSED;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
