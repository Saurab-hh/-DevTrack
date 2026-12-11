package com.devtrack.dao;

import com.devtrack.model.dto.DashboardMetrics;
import com.devtrack.model.dto.DeveloperWorkload;
import com.devtrack.model.dto.ProjectStats;
import com.devtrack.model.enums.IssueStatus;
import com.devtrack.model.enums.Severity;

import java.util.List;
import java.util.Map;

/**
 * Analytical aggregate queries for the dashboard and reporting views.
 */
public interface AnalyticsDao {

    DashboardMetrics getDashboardMetrics(Long projectId);

    List<DeveloperWorkload> getDeveloperWorkload(Long projectId);

    List<ProjectStats> getProjectStats();

    Map<IssueStatus, Integer> getStatusDistribution(Long projectId);

    Map<Severity, Integer> getSeverityDistribution(Long projectId);
}
