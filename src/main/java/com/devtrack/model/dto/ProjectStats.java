package com.devtrack.model.dto;

import com.devtrack.model.enums.ProjectStatus;

/**
 * Aggregated issue statistics per project.
 */
public class ProjectStats {

    private long projectId;
    private String projectKey;
    private String projectName;
    private ProjectStatus status;
    private int totalIssues;
    private int openIssues;
    private int inProgressIssues;
    private int resolvedOrClosedIssues;
    private int criticalBugs;
    private double avgResolutionHours;

    public long getProjectId() {
        return projectId;
    }

    public void setProjectId(long projectId) {
        this.projectId = projectId;
    }

    public String getProjectKey() {
        return projectKey;
    }

    public void setProjectKey(String projectKey) {
        this.projectKey = projectKey;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public void setStatus(ProjectStatus status) {
        this.status = status;
    }

    public int getTotalIssues() {
        return totalIssues;
    }

    public void setTotalIssues(int totalIssues) {
        this.totalIssues = totalIssues;
    }

    public int getOpenIssues() {
        return openIssues;
    }

    public void setOpenIssues(int openIssues) {
        this.openIssues = openIssues;
    }

    public int getInProgressIssues() {
        return inProgressIssues;
    }

    public void setInProgressIssues(int inProgressIssues) {
        this.inProgressIssues = inProgressIssues;
    }

    public int getResolvedOrClosedIssues() {
        return resolvedOrClosedIssues;
    }

    public void setResolvedOrClosedIssues(int resolvedOrClosedIssues) {
        this.resolvedOrClosedIssues = resolvedOrClosedIssues;
    }

    public int getCriticalBugs() {
        return criticalBugs;
    }

    public void setCriticalBugs(int criticalBugs) {
        this.criticalBugs = criticalBugs;
    }

    public double getAvgResolutionHours() {
        return avgResolutionHours;
    }

    public void setAvgResolutionHours(double avgResolutionHours) {
        this.avgResolutionHours = avgResolutionHours;
    }

    public int getCompletionPercent() {
        if (totalIssues <= 0) {
            return 0;
        }
        return (int) Math.round((resolvedOrClosedIssues * 100.0) / totalIssues);
    }
}
