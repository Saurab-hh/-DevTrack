package com.devtrack.service;

import com.devtrack.model.Issue;
import com.devtrack.model.dto.PriorityEvaluation;
import com.devtrack.model.dto.PriorityEvaluation.AttentionLevel;
import com.devtrack.model.enums.IssueStatus;
import com.devtrack.model.enums.Priority;
import com.devtrack.model.enums.Severity;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Transparent rule-based issue prioritization and escalation engine.
 * Combines severity, priority, due-date proximity/overdue status, unresolved age,
 * and reopened state without opaque heuristics.
 */
public class PriorityEngine {

    public PriorityEvaluation evaluate(Issue issue) {
        return evaluate(issue, LocalDate.now());
    }

    public PriorityEvaluation evaluate(Issue issue, LocalDate referenceDate) {
        if (issue == null) {
            throw new IllegalArgumentException("Issue must not be null.");
        }

        List<String> rules = new ArrayList<>();
        if (issue.getStatus() != null && issue.getStatus().isTerminalOrResolved()) {
            rules.add("Issue is " + issue.getStatus().getDisplayName() + " (no active escalation)");
            return new PriorityEvaluation(0, AttentionLevel.LOW, false, 0, rules);
        }

        int score = 0;

        Severity severity = issue.getSeverity();
        if (severity != null) {
            score += severity.getBaseScore();
            rules.add("Severity " + severity.getDisplayName() + " (+" + severity.getBaseScore() + ")");
        }

        Priority priority = issue.getPriority();
        if (priority != null) {
            score += priority.getBaseScore();
            rules.add("Priority " + priority.getDisplayName() + " (+" + priority.getBaseScore() + ")");
        }

        if (severity == Severity.CRITICAL && (priority == Priority.URGENT || priority == Priority.HIGH)) {
            score += 15;
            rules.add("Critical severity + High/Urgent priority escalation (+15)");
        }

        boolean overdue = false;
        LocalDate dueDate = issue.getDueDate();
        if (dueDate != null) {
            if (dueDate.isBefore(referenceDate)) {
                overdue = true;
                score += 25;
                rules.add("Overdue past due date " + dueDate + " (+25)");
            } else if (!dueDate.isAfter(referenceDate.plusDays(2))) {
                score += 10;
                rules.add("Due within 48 hours (" + dueDate + ") (+10)");
            }
        }

        long unresolvedDays = 0;
        if (issue.getCreatedAt() != null) {
            unresolvedDays = Math.max(0, ChronoUnit.DAYS.between(issue.getCreatedAt().toLocalDate(), referenceDate));
            if (unresolvedDays >= 14) {
                score += 20;
                rules.add("Unresolved for " + unresolvedDays + " days >= 14 (+20)");
            } else if (unresolvedDays >= 7) {
                score += 10;
                rules.add("Unresolved for " + unresolvedDays + " days >= 7 (+10)");
            }
        }

        if (issue.getStatus() == IssueStatus.REOPENED) {
            score += 10;
            rules.add("Reopened issue requires regression follow-up (+10)");
        }

        AttentionLevel level;
        if (score >= 70) {
            level = AttentionLevel.IMMEDIATE;
        } else if (score >= 45) {
            level = AttentionLevel.HIGH;
        } else if (score >= 25) {
            level = AttentionLevel.NORMAL;
        } else {
            level = AttentionLevel.LOW;
        }

        return new PriorityEvaluation(score, level, overdue, unresolvedDays, rules);
    }
}
