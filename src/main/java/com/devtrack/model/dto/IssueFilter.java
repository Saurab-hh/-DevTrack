package com.devtrack.model.dto;

import com.devtrack.model.enums.IssueStatus;
import com.devtrack.model.enums.Priority;
import com.devtrack.model.enums.Severity;

/**
 * Filter criteria for searching and filtering issues.
 */
public class IssueFilter {

    private Long projectId;
    private IssueStatus status;
    private Priority priority;
    private Severity severity;
    private Long assigneeId;
    private String searchQuery;

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public IssueStatus getStatus() {
        return status;
    }

    public void setStatus(IssueStatus status) {
        this.status = status;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public Severity getSeverity() {
        return severity;
    }

    public void setSeverity(Severity severity) {
        this.severity = severity;
    }

    public Long getAssigneeId() {
        return assigneeId;
    }

    public void setAssigneeId(Long assigneeId) {
        this.assigneeId = assigneeId;
    }

    public String getSearchQuery() {
        return searchQuery;
    }

    public void setSearchQuery(String searchQuery) {
        this.searchQuery = searchQuery;
    }
}
