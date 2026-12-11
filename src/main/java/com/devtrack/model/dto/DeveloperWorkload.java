package com.devtrack.model.dto;

/**
 * Aggregated issue workload per developer.
 */
public class DeveloperWorkload {

    private long developerId;
    private String developerName;
    private int totalAssigned;
    private int activeIssues;
    private int resolvedIssues;
    private int criticalIssues;

    public long getDeveloperId() {
        return developerId;
    }

    public void setDeveloperId(long developerId) {
        this.developerId = developerId;
    }

    public String getDeveloperName() {
        return developerName;
    }

    public void setDeveloperName(String developerName) {
        this.developerName = developerName;
    }

    public int getTotalAssigned() {
        return totalAssigned;
    }

    public void setTotalAssigned(int totalAssigned) {
        this.totalAssigned = totalAssigned;
    }

    public int getActiveIssues() {
        return activeIssues;
    }

    public void setActiveIssues(int activeIssues) {
        this.activeIssues = activeIssues;
    }

    public int getResolvedIssues() {
        return resolvedIssues;
    }

    public void setResolvedIssues(int resolvedIssues) {
        this.resolvedIssues = resolvedIssues;
    }

    public int getCriticalIssues() {
        return criticalIssues;
    }

    public void setCriticalIssues(int criticalIssues) {
        this.criticalIssues = criticalIssues;
    }
}
