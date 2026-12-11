package com.devtrack.model;

import com.devtrack.model.enums.ActivityAction;
import com.devtrack.model.enums.Role;

import java.time.LocalDateTime;

/**
 * Audit trail entry capturing an action performed on an issue.
 */
public class IssueActivity {

    private long id;
    private long issueId;
    private long actorId;
    private ActivityAction actionType;
    private String fieldName;
    private String oldValue;
    private String newValue;
    private String details;
    private LocalDateTime createdAt;

    // Joined display fields
    private String actorName;
    private Role actorRole;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getIssueId() {
        return issueId;
    }

    public void setIssueId(long issueId) {
        this.issueId = issueId;
    }

    public long getActorId() {
        return actorId;
    }

    public void setActorId(long actorId) {
        this.actorId = actorId;
    }

    public ActivityAction getActionType() {
        return actionType;
    }

    public void setActionType(ActivityAction actionType) {
        this.actionType = actionType;
    }

    public String getFieldName() {
        return fieldName;
    }

    public void setFieldName(String fieldName) {
        this.fieldName = fieldName;
    }

    public String getOldValue() {
        return oldValue;
    }

    public void setOldValue(String oldValue) {
        this.oldValue = oldValue;
    }

    public String getNewValue() {
        return newValue;
    }

    public void setNewValue(String newValue) {
        this.newValue = newValue;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getActorName() {
        return actorName;
    }

    public void setActorName(String actorName) {
        this.actorName = actorName;
    }

    public Role getActorRole() {
        return actorRole;
    }

    public void setActorRole(Role actorRole) {
        this.actorRole = actorRole;
    }
}
