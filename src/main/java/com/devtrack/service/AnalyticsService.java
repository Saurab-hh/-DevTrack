package com.devtrack.service;

import com.devtrack.dao.AnalyticsDao;
import com.devtrack.model.User;
import com.devtrack.model.dto.DashboardMetrics;
import com.devtrack.model.dto.DeveloperWorkload;
import com.devtrack.model.dto.ProjectStats;
import com.devtrack.model.enums.IssueStatus;
import com.devtrack.model.enums.Severity;

import java.util.List;
import java.util.Map;

/**
 * Provides analytical metrics and reporting summaries for the dashboard.
 */
public class AnalyticsService {

    private final AnalyticsDao analyticsDao;
    private final AuthorizationService authz;

    public AnalyticsService(AnalyticsDao analyticsDao, AuthorizationService authz) {
        this.analyticsDao = analyticsDao;
        this.authz = authz;
    }

    public DashboardMetrics getDashboardMetrics(User actor, Long projectId) {
        authz.requireAuthenticated(actor);
        return analyticsDao.getDashboardMetrics(projectId);
    }

    public List<DeveloperWorkload> getDeveloperWorkload(User actor, Long projectId) {
        authz.requireAuthenticated(actor);
        return analyticsDao.getDeveloperWorkload(projectId);
    }

    public List<ProjectStats> getProjectStats(User actor) {
        authz.requireAuthenticated(actor);
        return analyticsDao.getProjectStats();
    }

    public Map<IssueStatus, Integer> getStatusDistribution(User actor, Long projectId) {
        authz.requireAuthenticated(actor);
        return analyticsDao.getStatusDistribution(projectId);
    }

    public Map<Severity, Integer> getSeverityDistribution(User actor, Long projectId) {
        authz.requireAuthenticated(actor);
        return analyticsDao.getSeverityDistribution(projectId);
    }
}
