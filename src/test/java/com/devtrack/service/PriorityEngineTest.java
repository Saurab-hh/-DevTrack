package com.devtrack.service;

import com.devtrack.model.Issue;
import com.devtrack.model.dto.PriorityEvaluation;
import com.devtrack.model.dto.PriorityEvaluation.AttentionLevel;
import com.devtrack.model.enums.IssueStatus;
import com.devtrack.model.enums.Priority;
import com.devtrack.model.enums.Severity;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class PriorityEngineTest {

    private final PriorityEngine engine = new PriorityEngine();
    private final LocalDate today = LocalDate.of(2026, 6, 15);

    @Test
    void criticalSeverityWithHighPriorityTriggersImmediateAttention() {
        Issue issue = baseIssue(Severity.CRITICAL, Priority.HIGH, IssueStatus.OPEN);
        PriorityEvaluation eval = engine.evaluate(issue, today);

        assertEquals(AttentionLevel.IMMEDIATE, eval.getAttentionLevel());
        assertEquals(75, eval.getScore()); // 40 + 20 + 15
        assertTrue(eval.getTriggeredRules().stream().anyMatch(r -> r.contains("Critical severity")));
    }

    @Test
    void overdueUnresolvedIssueIsEscalated() {
        Issue issue = baseIssue(Severity.MEDIUM, Priority.MEDIUM, IssueStatus.IN_PROGRESS);
        issue.setDueDate(today.minusDays(3));

        PriorityEvaluation eval = engine.evaluate(issue, today);

        assertTrue(eval.isOverdue());
        assertEquals(50, eval.getScore()); // 15 + 10 + 25
        assertEquals(AttentionLevel.HIGH, eval.getAttentionLevel());
    }

    @Test
    void olderUnresolvedIssueReceivesAgeEscalation() {
        Issue issue = baseIssue(Severity.LOW, Priority.LOW, IssueStatus.OPEN);
        issue.setCreatedAt(LocalDateTime.of(2026, 5, 25, 10, 0)); // 21 days old

        PriorityEvaluation eval = engine.evaluate(issue, today);

        assertEquals(21, eval.getUnresolvedDays());
        assertEquals(30, eval.getScore()); // 5 + 5 + 20
        assertEquals(AttentionLevel.NORMAL, eval.getAttentionLevel());
    }

    @Test
    void reopenedIssueAddsRegressionEscalation() {
        Issue issue = baseIssue(Severity.HIGH, Priority.HIGH, IssueStatus.REOPENED);
        PriorityEvaluation eval = engine.evaluate(issue, today);

        assertEquals(55, eval.getScore()); // 25 + 20 + 10
        assertEquals(AttentionLevel.HIGH, eval.getAttentionLevel());
    }

    @Test
    void resolvedOrClosedIssuesHaveZeroEscalationScore() {
        Issue issue = baseIssue(Severity.CRITICAL, Priority.URGENT, IssueStatus.RESOLVED);
        issue.setDueDate(today.minusDays(10));

        PriorityEvaluation eval = engine.evaluate(issue, today);

        assertEquals(0, eval.getScore());
        assertEquals(AttentionLevel.LOW, eval.getAttentionLevel());
        assertFalse(eval.isOverdue());
    }

    private Issue baseIssue(Severity severity, Priority priority, IssueStatus status) {
        Issue issue = new Issue();
        issue.setSeverity(severity);
        issue.setPriority(priority);
        issue.setStatus(status);
        issue.setCreatedAt(today.atStartOfDay());
        return issue;
    }
}
