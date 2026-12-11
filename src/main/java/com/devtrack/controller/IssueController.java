package com.devtrack.controller;

import com.devtrack.model.Comment;
import com.devtrack.model.Issue;
import com.devtrack.model.IssueActivity;
import com.devtrack.model.IssueAssignment;
import com.devtrack.model.dto.IssueFilter;
import com.devtrack.model.dto.PriorityEvaluation;
import com.devtrack.model.enums.IssueStatus;
import com.devtrack.model.enums.IssueType;
import com.devtrack.model.enums.Priority;
import com.devtrack.model.enums.Severity;
import com.devtrack.service.AuthService;
import com.devtrack.service.CommentService;
import com.devtrack.service.IssueService;
import com.devtrack.service.PriorityEngine;

import java.time.LocalDate;
import java.util.List;

/**
 * Controller for issue CRUD, workflow transitions, comments, activity history, and priority evaluation.
 */
public class IssueController {

    private final AuthService authService;
    private final IssueService issueService;
    private final CommentService commentService;
    private final PriorityEngine priorityEngine;

    public IssueController(
            AuthService authService,
            IssueService issueService,
            CommentService commentService,
            PriorityEngine priorityEngine) {
        this.authService = authService;
        this.issueService = issueService;
        this.commentService = commentService;
        this.priorityEngine = priorityEngine;
    }

    public List<Issue> searchIssues(IssueFilter filter) {
        return issueService.searchIssues(authService.getCurrentUser(), filter);
    }

    public Issue getIssueById(long issueId) {
        return issueService.getIssueById(authService.getCurrentUser(), issueId);
    }

    public Issue createIssue(
            long projectId,
            String title,
            String description,
            IssueType type,
            Severity severity,
            Priority priority,
            Long assigneeId,
            LocalDate dueDate) {
        return issueService.createIssue(
                authService.getCurrentUser(), projectId, title, description,
                type, severity, priority, assigneeId, dueDate);
    }

    public Issue updateIssue(
            long issueId,
            String title,
            String description,
            IssueType type,
            Severity severity,
            Priority priority,
            LocalDate dueDate) {
        return issueService.updateIssue(
                authService.getCurrentUser(), issueId, title, description, type, severity, priority, dueDate);
    }

    public Issue assignIssue(long issueId, long assigneeId, String notes) {
        return issueService.assignIssue(authService.getCurrentUser(), issueId, assigneeId, notes);
    }

    public Issue transitionStatus(long issueId, IssueStatus targetStatus, String noteOrResolution) {
        return issueService.transitionStatus(authService.getCurrentUser(), issueId, targetStatus, noteOrResolution);
    }

    public void deleteIssue(long issueId) {
        issueService.deleteIssue(authService.getCurrentUser(), issueId);
    }

    public Comment addComment(long issueId, String body) {
        return commentService.addComment(authService.getCurrentUser(), issueId, body);
    }

    public List<Comment> getComments(long issueId) {
        return commentService.getCommentsForIssue(authService.getCurrentUser(), issueId);
    }

    public List<IssueActivity> getActivityHistory(long issueId) {
        return issueService.getActivityHistory(authService.getCurrentUser(), issueId);
    }

    public List<IssueAssignment> getAssignmentHistory(long issueId) {
        return issueService.getAssignmentHistory(authService.getCurrentUser(), issueId);
    }

    public PriorityEvaluation evaluatePriority(Issue issue) {
        return priorityEngine.evaluate(issue);
    }
}
