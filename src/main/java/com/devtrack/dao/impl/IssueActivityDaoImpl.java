package com.devtrack.dao.impl;

import com.devtrack.config.ConnectionManager;
import com.devtrack.dao.IssueActivityDao;
import com.devtrack.model.IssueActivity;
import com.devtrack.model.enums.ActivityAction;
import com.devtrack.model.enums.Role;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC implementation of {@link IssueActivityDao}.
 */
public class IssueActivityDaoImpl implements IssueActivityDao {

    private final ConnectionManager connectionManager;

    public IssueActivityDaoImpl(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public IssueActivity create(Connection conn, IssueActivity activity) {
        String sql = "INSERT INTO issue_activity (issue_id, actor_id, action_type, field_name, "
                + "old_value, new_value, details) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, activity.getIssueId());
            ps.setLong(2, activity.getActorId());
            ps.setString(3, activity.getActionType().name());
            ps.setString(4, activity.getFieldName());
            ps.setString(5, activity.getOldValue());
            ps.setString(6, activity.getNewValue());
            ps.setString(7, activity.getDetails());
            ps.executeUpdate();

            activity.setId(JdbcHelper.extractGeneratedId(ps));
            return activity;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Recording issue activity", ex);
        }
    }

    @Override
    public List<IssueActivity> findByIssueId(long issueId) {
        String sql = "SELECT a.id, a.issue_id, a.actor_id, a.action_type, a.field_name, "
                + "a.old_value, a.new_value, a.details, a.created_at, "
                + "u.full_name AS actor_name, u.role AS actor_role "
                + "FROM issue_activity a "
                + "JOIN users u ON u.id = a.actor_id "
                + "WHERE a.issue_id = ? "
                + "ORDER BY a.created_at ASC, a.id ASC";
        List<IssueActivity> items = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, issueId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    IssueActivity a = new IssueActivity();
                    a.setId(rs.getLong("id"));
                    a.setIssueId(rs.getLong("issue_id"));
                    a.setActorId(rs.getLong("actor_id"));
                    a.setActionType(ActivityAction.valueOf(rs.getString("action_type")));
                    a.setFieldName(rs.getString("field_name"));
                    a.setOldValue(rs.getString("old_value"));
                    a.setNewValue(rs.getString("new_value"));
                    a.setDetails(rs.getString("details"));
                    a.setCreatedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("created_at")));
                    a.setActorName(rs.getString("actor_name"));
                    a.setActorRole(Role.valueOf(rs.getString("actor_role")));
                    items.add(a);
                }
            }
            return items;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Loading issue activity history", ex);
        }
    }
}
