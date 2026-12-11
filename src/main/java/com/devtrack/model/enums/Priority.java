package com.devtrack.model.enums;

/**
 * Business urgency priority of an issue with base weight for prioritization rules.
 */
public enum Priority {
    URGENT("Urgent", 30),
    HIGH("High", 20),
    MEDIUM("Medium", 10),
    LOW("Low", 5);

    private final String displayName;
    private final int baseScore;

    Priority(String displayName, int baseScore) {
        this.displayName = displayName;
        this.baseScore = baseScore;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getBaseScore() {
        return baseScore;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
