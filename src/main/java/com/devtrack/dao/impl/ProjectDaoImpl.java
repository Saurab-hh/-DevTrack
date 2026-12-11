package com.devtrack.dao.impl;

import com.devtrack.config.ConnectionManager;
import com.devtrack.dao.ProjectDao;
import com.devtrack.model.Project;
import com.devtrack.model.enums.ProjectStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link ProjectDao} using aggregate joins for issue and member counts.
 */
public class ProjectDaoImpl implements ProjectDao {

    private static final String SELECT_WITH_STATS =
            "SELECT p.id, p.project_key, p.name, p.description, p.status, p.start_date, "
            + "p.target_end_date, p.created_by, u.full_name AS created_by_name, "
            + "p.created_at, p.updated_at, "
            + "(SELECT COUNT(*) FROM issues i WHERE i.project_id = p.id) AS total_issues, "
            + "(SELECT COUNT(*) FROM issues i WHERE i.project_id = p.id AND i.status IN ('RESOLVED', 'CLOSED')) AS resolved_issues, "
            + "(SELECT COUNT(*) FROM project_members pm WHERE pm.project_id = p.id) AS member_count "
            + "FROM projects p "
            + "JOIN users u ON u.id = p.created_by ";

    private final ConnectionManager connectionManager;

    public ProjectDaoImpl(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public Project create(Project project) {
        try (Connection conn = connectionManager.getConnection()) {
            return create(conn, project);
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Creating project", ex);
        }
    }

    @Override
    public Project create(Connection conn, Project project) {
        String sql = "INSERT INTO projects (project_key, name, description, status, start_date, target_end_date, created_by) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, project.getProjectKey());
            ps.setString(2, project.getName());
            ps.setString(3, project.getDescription());
            ps.setString(4, project.getStatus().name());
            ps.setDate(5, JdbcHelper.toDate(project.getStartDate()));
            ps.setDate(6, JdbcHelper.toDate(project.getTargetEndDate()));
            ps.setLong(7, project.getCreatedBy());
            ps.executeUpdate();

            long id = JdbcHelper.extractGeneratedId(ps);
            project.setId(id);
            return project;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Creating project", ex);
        }
    }

    @Override
    public Optional<Project> findById(long id) {
        List<Project> results = queryProjects(SELECT_WITH_STATS + "WHERE p.id = ?", ps -> ps.setLong(1, id));
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    @Override
    public Optional<Project> findByKey(String projectKey) {
        List<Project> results = queryProjects(
                SELECT_WITH_STATS + "WHERE p.project_key = ?",
                ps -> ps.setString(1, projectKey)
        );
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    @Override
    public List<Project> findAll() {
        return queryProjects(SELECT_WITH_STATS + "ORDER BY p.created_at DESC", ps -> { });
    }

    @Override
    public List<Project> findByMemberUserId(long userId) {
        String sql = SELECT_WITH_STATS
                + "WHERE EXISTS (SELECT 1 FROM project_members pm WHERE pm.project_id = p.id AND pm.user_id = ?) "
                + "OR p.created_by = ? "
                + "ORDER BY p.created_at DESC";
        return queryProjects(sql, ps -> {
            ps.setLong(1, userId);
            ps.setLong(2, userId);
        });
    }

    @Override
    public boolean update(Project project) {
        String sql = "UPDATE projects SET project_key = ?, name = ?, description = ?, status = ?, "
                + "start_date = ?, target_end_date = ? WHERE id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, project.getProjectKey());
            ps.setString(2, project.getName());
            ps.setString(3, project.getDescription());
            ps.setString(4, project.getStatus().name());
            ps.setDate(5, JdbcHelper.toDate(project.getStartDate()));
            ps.setDate(6, JdbcHelper.toDate(project.getTargetEndDate()));
            ps.setLong(7, project.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Updating project", ex);
        }
    }

    @Override
    public boolean deleteById(long id) {
        String sql = "DELETE FROM projects WHERE id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Deleting project", ex);
        }
    }

    @FunctionalInterface
    private interface Binder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private List<Project> queryProjects(String sql, Binder binder) {
        List<Project> list = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Querying projects", ex);
        }
    }

    private Project mapRow(ResultSet rs) throws SQLException {
        Project p = new Project();
        p.setId(rs.getLong("id"));
        p.setProjectKey(rs.getString("project_key"));
        p.setName(rs.getString("name"));
        p.setDescription(rs.getString("description"));
        p.setStatus(ProjectStatus.valueOf(rs.getString("status")));
        p.setStartDate(JdbcHelper.toLocalDate(rs.getDate("start_date")));
        p.setTargetEndDate(JdbcHelper.toLocalDate(rs.getDate("target_end_date")));
        p.setCreatedBy(rs.getLong("created_by"));
        p.setCreatedByName(rs.getString("created_by_name"));
        p.setTotalIssues(rs.getInt("total_issues"));
        p.setResolvedIssues(rs.getInt("resolved_issues"));
        p.setMemberCount(rs.getInt("member_count"));
        p.setCreatedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("created_at")));
        p.setUpdatedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("updated_at")));
        return p;
    }
}
