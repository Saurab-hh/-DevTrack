package com.devtrack.controller;

import com.devtrack.model.dto.DashboardMetrics;
import com.devtrack.model.dto.DeveloperWorkload;
import com.devtrack.model.dto.ProjectStats;
import com.devtrack.model.enums.IssueStatus;
import com.devtrack.model.enums.Severity;
import com.devtrack.service.AnalyticsService;
import com.devtrack.service.AuthService;

import java.util.List;
import java.util.Map;

/**
 * Controller providing KPI metrics, workload breakdown, and chart datasets.
 */
public class DashboardController {

    private final AuthService authService;
    private final AnalyticsService analyticsService;

    public DashboardController(AuthService authService, AnalyticsService analyticsService) {
        this.authService = authService;
        this.analyticsService = analyticsService;
    }

    public DashboardMetrics getMetrics(Long projectId) {
        return analyticsService.getDashboardMetrics(authService.getCurrentUser(), projectId);
    }

    public List<DeveloperWorkload> getDeveloperWorkload(Long projectId) {
        return analyticsService.getDeveloperWorkload(authService.getCurrentUser(), projectId);
    }

    public List<ProjectStats> getProjectStats() {
        return analyticsService.getProjectStats(authService.getCurrentUser());
    }

    public Map<IssueStatus, Integer> getStatusDistribution(Long projectId) {
        return analyticsService.getStatusDistribution(authService.getCurrentUser(), projectId);
    }

    public Map<Severity, Integer> getSeverityDistribution(Long projectId) {
        return analyticsService.getSeverityDistribution(authService.getCurrentUser(), projectId);
    }
}
