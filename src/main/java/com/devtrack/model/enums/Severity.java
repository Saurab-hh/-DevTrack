package com.devtrack.model.enums;

/**
 * Technical impact severity of an issue with base weight for prioritization rules.
 */
public enum Severity {
    CRITICAL("Critical", 40),
    HIGH("High", 25),
    MEDIUM("Medium", 15),
    LOW("Low", 5);

    private final String displayName;
    private final int baseScore;

    Severity(String displayName, int baseScore) {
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
