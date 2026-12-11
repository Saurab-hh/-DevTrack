package com.devtrack.dao.impl;

import com.devtrack.config.ConnectionManager;
import com.devtrack.dao.ProjectMemberDao;
import com.devtrack.model.ProjectMember;
import com.devtrack.model.enums.ProjectRole;
import com.devtrack.model.enums.Role;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC implementation of {@link ProjectMemberDao}.
 */
public class ProjectMemberDaoImpl implements ProjectMemberDao {

    private final ConnectionManager connectionManager;

    public ProjectMemberDaoImpl(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public ProjectMember addMember(ProjectMember member) {
        try (Connection conn = connectionManager.getConnection()) {
            return addMember(conn, member);
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Adding project member", ex);
        }
    }

    @Override
    public ProjectMember addMember(Connection conn, ProjectMember member) {
        String sql = "INSERT INTO project_members (project_id, user_id, project_role) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, member.getProjectId());
            ps.setLong(2, member.getUserId());
            ps.setString(3, member.getProjectRole().name());
            ps.executeUpdate();

            member.setId(JdbcHelper.extractGeneratedId(ps));
            return member;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Adding project member", ex);
        }
    }

    @Override
    public boolean removeMember(long projectId, long userId) {
        String sql = "DELETE FROM project_members WHERE project_id = ? AND user_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, projectId);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Removing project member", ex);
        }
    }

    @Override
    public boolean isMember(long projectId, long userId) {
        String sql = "SELECT 1 FROM project_members WHERE project_id = ? AND user_id = ? LIMIT 1";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, projectId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Checking project membership", ex);
        }
    }

    @Override
    public List<ProjectMember> findByProjectId(long projectId) {
        String sql = "SELECT pm.id, pm.project_id, pm.user_id, pm.project_role, pm.joined_at, "
                + "u.username, u.full_name, u.email, u.role AS system_role "
                + "FROM project_members pm "
                + "JOIN users u ON u.id = pm.user_id "
                + "WHERE pm.project_id = ? "
                + "ORDER BY u.full_name ASC";
        List<ProjectMember> members = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, projectId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ProjectMember m = new ProjectMember();
                    m.setId(rs.getLong("id"));
                    m.setProjectId(rs.getLong("project_id"));
                    m.setUserId(rs.getLong("user_id"));
                    m.setProjectRole(ProjectRole.valueOf(rs.getString("project_role")));
                    m.setJoinedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("joined_at")));
                    m.setUsername(rs.getString("username"));
                    m.setFullName(rs.getString("full_name"));
                    m.setEmail(rs.getString("email"));
                    m.setSystemRole(Role.valueOf(rs.getString("system_role")));
                    members.add(m);
                }
            }
            return members;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Listing project members", ex);
        }
    }
}
