package com.devtrack.dao.impl;

import com.devtrack.config.ConnectionManager;
import com.devtrack.dao.AnalyticsDao;
import com.devtrack.model.dto.DashboardMetrics;
import com.devtrack.model.dto.DeveloperWorkload;
import com.devtrack.model.dto.ProjectStats;
import com.devtrack.model.enums.IssueStatus;
import com.devtrack.model.enums.ProjectStatus;
import com.devtrack.model.enums.Severity;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * JDBC analytics queries using aggregate functions, JOINs, GROUP BY, and HAVING.
 */
public class AnalyticsDaoImpl implements AnalyticsDao {

    private final ConnectionManager connectionManager;

    public AnalyticsDaoImpl(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public DashboardMetrics getDashboardMetrics(Long projectId) {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) AS total_issues, "
                + "COALESCE(SUM(CASE WHEN status = 'OPEN' THEN 1 ELSE 0 END), 0) AS open_issues, "
                + "COALESCE(SUM(CASE WHEN status = 'IN_PROGRESS' THEN 1 ELSE 0 END), 0) AS in_progress_issues, "
                + "COALESCE(SUM(CASE WHEN status = 'RESOLVED' THEN 1 ELSE 0 END), 0) AS resolved_issues, "
                + "COALESCE(SUM(CASE WHEN status = 'CLOSED' THEN 1 ELSE 0 END), 0) AS closed_issues, "
                + "COALESCE(SUM(CASE WHEN status = 'REOPENED' THEN 1 ELSE 0 END), 0) AS reopened_issues, "
                + "COALESCE(SUM(CASE WHEN issue_type = 'BUG' AND severity = 'CRITICAL' "
                + "AND status NOT IN ('RESOLVED', 'CLOSED') THEN 1 ELSE 0 END), 0) AS critical_bugs, "
                + "COALESCE(SUM(CASE WHEN due_date IS NOT NULL AND due_date < CURDATE() "
                + "AND status NOT IN ('RESOLVED', 'CLOSED') THEN 1 ELSE 0 END), 0) AS overdue_issues, "
                + "COALESCE(AVG(CASE WHEN resolved_at IS NOT NULL "
                + "THEN TIMESTAMPDIFF(MINUTE, created_at, resolved_at) / 60.0 ELSE NULL END), 0) AS avg_resolution_hours "
                + "FROM issues "
        );
        if (projectId != null) {
            sql.append("WHERE project_id = ? ");
        }

        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (projectId != null) {
                ps.setLong(1, projectId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                DashboardMetrics metrics = new DashboardMetrics();
                if (rs.next()) {
                    metrics.setTotalIssues(rs.getInt("total_issues"));
                    metrics.setOpenIssues(rs.getInt("open_issues"));
                    metrics.setInProgressIssues(rs.getInt("in_progress_issues"));
                    metrics.setResolvedIssues(rs.getInt("resolved_issues"));
                    metrics.setClosedIssues(rs.getInt("closed_issues"));
                    metrics.setReopenedIssues(rs.getInt("reopened_issues"));
                    metrics.setCriticalBugs(rs.getInt("critical_bugs"));
                    metrics.setOverdueIssues(rs.getInt("overdue_issues"));
                    metrics.setAverageResolutionHours(rs.getDouble("avg_resolution_hours"));
                }
                return metrics;
            }
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Loading dashboard metrics", ex);
        }
    }

    @Override
    public List<DeveloperWorkload> getDeveloperWorkload(Long projectId) {
        StringBuilder sql = new StringBuilder(
                "SELECT u.id AS developer_id, u.full_name AS developer_name, "
                + "COUNT(i.id) AS total_assigned, "
                + "COALESCE(SUM(CASE WHEN i.status IN ('OPEN', 'IN_PROGRESS', 'REOPENED') THEN 1 ELSE 0 END), 0) AS active_issues, "
                + "COALESCE(SUM(CASE WHEN i.status IN ('RESOLVED', 'CLOSED') THEN 1 ELSE 0 END), 0) AS resolved_issues, "
                + "COALESCE(SUM(CASE WHEN i.severity = 'CRITICAL' AND i.status NOT IN ('RESOLVED', 'CLOSED') THEN 1 ELSE 0 END), 0) AS critical_issues "
                + "FROM users u "
                + "LEFT JOIN issues i ON i.assignee_id = u.id "
        );
        if (projectId != null) {
            sql.append("AND i.project_id = ? ");
        }
        sql.append("WHERE u.role = 'DEVELOPER' AND u.is_active = TRUE ")
           .append("GROUP BY u.id, u.full_name ")
           .append("HAVING COUNT(i.id) >= 0 ")
           .append("ORDER BY active_issues DESC, total_assigned DESC, u.full_name ASC");

        List<DeveloperWorkload> list = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (projectId != null) {
                ps.setLong(1, projectId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DeveloperWorkload dw = new DeveloperWorkload();
                    dw.setDeveloperId(rs.getLong("developer_id"));
                    dw.setDeveloperName(rs.getString("developer_name"));
                    dw.setTotalAssigned(rs.getInt("total_assigned"));
                    dw.setActiveIssues(rs.getInt("active_issues"));
                    dw.setResolvedIssues(rs.getInt("resolved_issues"));
                    dw.setCriticalIssues(rs.getInt("critical_issues"));
                    list.add(dw);
                }
            }
            return list;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Loading developer workload", ex);
        }
    }

    @Override
    public List<ProjectStats> getProjectStats() {
        String sql = "SELECT p.id AS project_id, p.project_key, p.name AS project_name, p.status, "
                + "COUNT(i.id) AS total_issues, "
                + "COALESCE(SUM(CASE WHEN i.status IN ('OPEN', 'REOPENED') THEN 1 ELSE 0 END), 0) AS open_issues, "
                + "COALESCE(SUM(CASE WHEN i.status = 'IN_PROGRESS' THEN 1 ELSE 0 END), 0) AS in_progress_issues, "
                + "COALESCE(SUM(CASE WHEN i.status IN ('RESOLVED', 'CLOSED') THEN 1 ELSE 0 END), 0) AS resolved_or_closed, "
                + "COALESCE(SUM(CASE WHEN i.issue_type = 'BUG' AND i.severity = 'CRITICAL' "
                + "AND i.status NOT IN ('RESOLVED', 'CLOSED') THEN 1 ELSE 0 END), 0) AS critical_bugs, "
                + "COALESCE(AVG(CASE WHEN i.resolved_at IS NOT NULL "
                + "THEN TIMESTAMPDIFF(MINUTE, i.created_at, i.resolved_at) / 60.0 ELSE NULL END), 0) AS avg_resolution_hours "
                + "FROM projects p "
                + "LEFT JOIN issues i ON i.project_id = p.id "
                + "GROUP BY p.id, p.project_key, p.name, p.status "
                + "ORDER BY total_issues DESC, p.name ASC";

        List<ProjectStats> list = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ProjectStats psRow = new ProjectStats();
                psRow.setProjectId(rs.getLong("project_id"));
                psRow.setProjectKey(rs.getString("project_key"));
                psRow.setProjectName(rs.getString("project_name"));
                psRow.setStatus(ProjectStatus.valueOf(rs.getString("status")));
                psRow.setTotalIssues(rs.getInt("total_issues"));
                psRow.setOpenIssues(rs.getInt("open_issues"));
                psRow.setInProgressIssues(rs.getInt("in_progress_issues"));
                psRow.setResolvedOrClosedIssues(rs.getInt("resolved_or_closed"));
                psRow.setCriticalBugs(rs.getInt("critical_bugs"));
                psRow.setAvgResolutionHours(rs.getDouble("avg_resolution_hours"));
                list.add(psRow);
            }
            return list;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Loading project statistics", ex);
        }
    }

    @Override
    public Map<IssueStatus, Integer> getStatusDistribution(Long projectId) {
        Map<IssueStatus, Integer> map = new EnumMap<>(IssueStatus.class);
        for (IssueStatus s : IssueStatus.values()) {
            map.put(s, 0);
        }
        StringBuilder sql = new StringBuilder("SELECT status, COUNT(*) AS cnt FROM issues ");
        if (projectId != null) {
            sql.append("WHERE project_id = ? ");
        }
        sql.append("GROUP BY status");

        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (projectId != null) {
                ps.setLong(1, projectId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(IssueStatus.valueOf(rs.getString("status")), rs.getInt("cnt"));
                }
            }
            return map;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Loading status distribution", ex);
        }
    }

    @Override
    public Map<Severity, Integer> getSeverityDistribution(Long projectId) {
        Map<Severity, Integer> map = new EnumMap<>(Severity.class);
        for (Severity s : Severity.values()) {
            map.put(s, 0);
        }
        StringBuilder sql = new StringBuilder("SELECT severity, COUNT(*) AS cnt FROM issues ");
        if (projectId != null) {
            sql.append("WHERE project_id = ? ");
        }
        sql.append("GROUP BY severity");

        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (projectId != null) {
                ps.setLong(1, projectId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(Severity.valueOf(rs.getString("severity")), rs.getInt("cnt"));
                }
            }
            return map;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Loading severity distribution", ex);
        }
    }
}
