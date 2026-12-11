package com.devtrack.model.enums;

/**
 * Audit action types recorded in issue_activity.
 */
public enum ActivityAction {
    CREATED("Created"),
    UPDATED("Updated"),
    STATUS_CHANGED("Status Changed"),
    ASSIGNED("Assigned"),
    REASSIGNED("Reassigned"),
    COMMENT_ADDED("Comment Added"),
    REOPENED("Reopened"),
    RESOLVED("Resolved"),
    CLOSED("Closed");

    private final String displayName;

    ActivityAction(String displayName) {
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
