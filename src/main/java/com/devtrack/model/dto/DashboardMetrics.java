package com.devtrack.model.dto;

/**
 * Top-level KPI metrics displayed on the DevTrack analytics dashboard.
 */
public class DashboardMetrics {

    private int totalIssues;
    private int openIssues;
    private int inProgressIssues;
    private int resolvedIssues;
    private int closedIssues;
    private int reopenedIssues;
    private int criticalBugs;
    private int overdueIssues;
    private double averageResolutionHours;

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

    public int getResolvedIssues() {
        return resolvedIssues;
    }

    public void setResolvedIssues(int resolvedIssues) {
        this.resolvedIssues = resolvedIssues;
    }

    public int getClosedIssues() {
        return closedIssues;
    }

    public void setClosedIssues(int closedIssues) {
        this.closedIssues = closedIssues;
    }

    public int getReopenedIssues() {
        return reopenedIssues;
    }

    public void setReopenedIssues(int reopenedIssues) {
        this.reopenedIssues = reopenedIssues;
    }

    public int getCriticalBugs() {
        return criticalBugs;
    }

    public void setCriticalBugs(int criticalBugs) {
        this.criticalBugs = criticalBugs;
    }

    public int getOverdueIssues() {
        return overdueIssues;
    }

    public void setOverdueIssues(int overdueIssues) {
        this.overdueIssues = overdueIssues;
    }

    public double getAverageResolutionHours() {
        return averageResolutionHours;
    }

    public void setAverageResolutionHours(double averageResolutionHours) {
        this.averageResolutionHours = averageResolutionHours;
    }
}
