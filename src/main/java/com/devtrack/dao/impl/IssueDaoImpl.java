package com.devtrack.dao.impl;

import com.devtrack.config.ConnectionManager;
import com.devtrack.dao.IssueDao;
import com.devtrack.model.Issue;
import com.devtrack.model.dto.IssueFilter;
import com.devtrack.model.enums.IssueStatus;
import com.devtrack.model.enums.IssueType;
import com.devtrack.model.enums.Priority;
import com.devtrack.model.enums.Severity;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link IssueDao} with dynamic parameterized filtering and joins.
 */
public class IssueDaoImpl implements IssueDao {

    private static final String BASE_SELECT =
            "SELECT i.id, i.issue_code, i.project_id, i.title, i.description, i.issue_type, "
            + "i.severity, i.priority, i.status, i.reporter_id, i.assignee_id, i.resolution_notes, "
            + "i.due_date, i.created_at, i.updated_at, i.resolved_at, i.closed_at, "
            + "p.project_key, p.name AS project_name, "
            + "rep.full_name AS reporter_name, "
            + "asg.full_name AS assignee_name "
            + "FROM issues i "
            + "JOIN projects p ON p.id = i.project_id "
            + "JOIN users rep ON rep.id = i.reporter_id "
            + "LEFT JOIN users asg ON asg.id = i.assignee_id ";

    private final ConnectionManager connectionManager;

    public IssueDaoImpl(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public Issue create(Connection conn, Issue issue) {
        String sql = "INSERT INTO issues (issue_code, project_id, title, description, issue_type, "
                + "severity, priority, status, reporter_id, assignee_id, due_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, issue.getIssueCode());
            ps.setLong(2, issue.getProjectId());
            ps.setString(3, issue.getTitle());
            ps.setString(4, issue.getDescription());
            ps.setString(5, issue.getIssueType().name());
            ps.setString(6, issue.getSeverity().name());
            ps.setString(7, issue.getPriority().name());
            ps.setString(8, issue.getStatus().name());
            ps.setLong(9, issue.getReporterId());
            if (issue.getAssigneeId() != null) {
                ps.setLong(10, issue.getAssigneeId());
            } else {
                ps.setNull(10, Types.BIGINT);
            }
            ps.setDate(11, JdbcHelper.toDate(issue.getDueDate()));
            ps.executeUpdate();

            issue.setId(JdbcHelper.extractGeneratedId(ps));
            return issue;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Creating issue", ex);
        }
    }

    @Override
    public Optional<Issue> findById(long id) {
        List<Issue> list = queryIssues(BASE_SELECT + "WHERE i.id = ?", List.of(id));
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public Optional<Issue> findByCode(String issueCode) {
        List<Issue> list = queryIssues(BASE_SELECT + "WHERE i.issue_code = ?", List.of(issueCode));
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<Issue> findAll(IssueFilter filter) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (filter != null) {
            if (filter.getProjectId() != null) {
                sql.append("AND i.project_id = ? ");
                params.add(filter.getProjectId());
            }
            if (filter.getStatus() != null) {
                sql.append("AND i.status = ? ");
                params.add(filter.getStatus().name());
            }
            if (filter.getPriority() != null) {
                sql.append("AND i.priority = ? ");
                params.add(filter.getPriority().name());
            }
            if (filter.getSeverity() != null) {
                sql.append("AND i.severity = ? ");
                params.add(filter.getSeverity().name());
            }
            if (filter.getAssigneeId() != null) {
                if (filter.getAssigneeId() == -1L) {
                    sql.append("AND i.assignee_id IS NULL ");
                } else {
                    sql.append("AND i.assignee_id = ? ");
                    params.add(filter.getAssigneeId());
                }
            }
            if (filter.getSearchQuery() != null && !filter.getSearchQuery().isBlank()) {
                String pattern = "%" + filter.getSearchQuery().trim() + "%";
                sql.append("AND (i.issue_code LIKE ? OR i.title LIKE ? OR CAST(i.id AS CHAR) = ?) ");
                params.add(pattern);
                params.add(pattern);
                params.add(filter.getSearchQuery().trim());
            }
        }

        sql.append("ORDER BY i.updated_at DESC, i.id DESC");
        return queryIssues(sql.toString(), params);
    }

    @Override
    public List<Issue> findByAssigneeId(long assigneeId) {
        IssueFilter filter = new IssueFilter();
        filter.setAssigneeId(assigneeId);
        return findAll(filter);
    }

    @Override
    public int nextSequenceNumberForProject(Connection conn, long projectId) {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING_INDEX(issue_code, '-', -1) AS UNSIGNED)), 0) + 1 "
                + "FROM issues WHERE project_id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, projectId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 1;
            }
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Generating issue sequence number", ex);
        }
    }

    @Override
    public boolean update(Connection conn, Issue issue) {
        String sql = "UPDATE issues SET title = ?, description = ?, issue_type = ?, severity = ?, "
                + "priority = ?, due_date = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, issue.getTitle());
            ps.setString(2, issue.getDescription());
            ps.setString(3, issue.getIssueType().name());
            ps.setString(4, issue.getSeverity().name());
            ps.setString(5, issue.getPriority().name());
            ps.setDate(6, JdbcHelper.toDate(issue.getDueDate()));
            ps.setLong(7, issue.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Updating issue", ex);
        }
    }

    @Override
    public boolean updateAssignee(Connection conn, long issueId, Long assigneeId) {
        String sql = "UPDATE issues SET assignee_id = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (assigneeId != null) {
                ps.setLong(1, assigneeId);
            } else {
                ps.setNull(1, Types.BIGINT);
            }
            ps.setLong(2, issueId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Assigning issue", ex);
        }
    }

    @Override
    public boolean updateStatus(
            Connection conn,
            long issueId,
            IssueStatus status,
            String resolutionNotes,
            LocalDateTime resolvedAt,
            LocalDateTime closedAt) {
        String sql = "UPDATE issues SET status = ?, resolution_notes = ?, resolved_at = ?, closed_at = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, resolutionNotes);
            ps.setTimestamp(3, JdbcHelper.toTimestamp(resolvedAt));
            ps.setTimestamp(4, JdbcHelper.toTimestamp(closedAt));
            ps.setLong(5, issueId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Updating issue status", ex);
        }
    }

    @Override
    public boolean deleteById(long id) {
        String sql = "DELETE FROM issues WHERE id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Deleting issue", ex);
        }
    }

    private List<Issue> queryIssues(String sql, List<Object> params) {
        List<Issue> list = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Querying issues", ex);
        }
    }

    private Issue mapRow(ResultSet rs) throws SQLException {
        Issue issue = new Issue();
        issue.setId(rs.getLong("id"));
        issue.setIssueCode(rs.getString("issue_code"));
        issue.setProjectId(rs.getLong("project_id"));
        issue.setTitle(rs.getString("title"));
        issue.setDescription(rs.getString("description"));
        issue.setIssueType(IssueType.valueOf(rs.getString("issue_type")));
        issue.setSeverity(Severity.valueOf(rs.getString("severity")));
        issue.setPriority(Priority.valueOf(rs.getString("priority")));
        issue.setStatus(IssueStatus.valueOf(rs.getString("status")));
        issue.setReporterId(rs.getLong("reporter_id"));
        issue.setAssigneeId(JdbcHelper.getNullableLong(rs, "assignee_id"));
        issue.setResolutionNotes(rs.getString("resolution_notes"));
        issue.setDueDate(JdbcHelper.toLocalDate(rs.getDate("due_date")));
        issue.setCreatedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("created_at")));
        issue.setUpdatedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("updated_at")));
        issue.setResolvedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("resolved_at")));
        issue.setClosedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("closed_at")));
        issue.setProjectKey(rs.getString("project_key"));
        issue.setProjectName(rs.getString("project_name"));
        issue.setReporterName(rs.getString("reporter_name"));
        issue.setAssigneeName(rs.getString("assignee_name"));
        return issue;
    }
}
