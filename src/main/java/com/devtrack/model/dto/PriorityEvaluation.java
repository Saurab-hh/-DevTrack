package com.devtrack.model.dto;

import java.util.List;

/**
 * Result of the rule-based issue prioritization and escalation engine.
 */
public class PriorityEvaluation {

    public enum AttentionLevel {
        IMMEDIATE("Immediate Attention"),
        HIGH("High Attention"),
        NORMAL("Normal"),
        LOW("Low");

        private final String label;

        AttentionLevel(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private final int score;
    private final AttentionLevel attentionLevel;
    private final boolean overdue;
    private final long unresolvedDays;
    private final List<String> triggeredRules;

    public PriorityEvaluation(
            int score,
            AttentionLevel attentionLevel,
            boolean overdue,
            long unresolvedDays,
            List<String> triggeredRules) {
        this.score = score;
        this.attentionLevel = attentionLevel;
        this.overdue = overdue;
        this.unresolvedDays = unresolvedDays;
        this.triggeredRules = List.copyOf(triggeredRules);
    }

    public int getScore() {
        return score;
    }

    public AttentionLevel getAttentionLevel() {
        return attentionLevel;
    }

    public boolean isOverdue() {
        return overdue;
    }

    public long getUnresolvedDays() {
        return unresolvedDays;
    }

    public List<String> getTriggeredRules() {
        return triggeredRules;
    }

    public String getSummary() {
        return String.format("%s (Score: %d)", attentionLevel.getLabel(), score);
    }
}
