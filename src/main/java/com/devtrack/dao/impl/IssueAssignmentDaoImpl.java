package com.devtrack.dao.impl;

import com.devtrack.config.ConnectionManager;
import com.devtrack.dao.IssueAssignmentDao;
import com.devtrack.model.IssueAssignment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC implementation of {@link IssueAssignmentDao}.
 */
public class IssueAssignmentDaoImpl implements IssueAssignmentDao {

    private final ConnectionManager connectionManager;

    public IssueAssignmentDaoImpl(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public void closeActiveAssignments(Connection conn, long issueId) {
        String sql = "UPDATE issue_assignments SET unassigned_at = CURRENT_TIMESTAMP "
                + "WHERE issue_id = ? AND unassigned_at IS NULL";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, issueId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Closing active assignment", ex);
        }
    }

    @Override
    public IssueAssignment create(Connection conn, IssueAssignment assignment) {
        String sql = "INSERT INTO issue_assignments (issue_id, assignee_id, assigned_by, notes) "
                + "VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, assignment.getIssueId());
            ps.setLong(2, assignment.getAssigneeId());
            ps.setLong(3, assignment.getAssignedBy());
            ps.setString(4, assignment.getNotes());
            ps.executeUpdate();

            assignment.setId(JdbcHelper.extractGeneratedId(ps));
            return assignment;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Creating issue assignment record", ex);
        }
    }

    @Override
    public List<IssueAssignment> findByIssueId(long issueId) {
        String sql = "SELECT ia.id, ia.issue_id, ia.assignee_id, ia.assigned_by, "
                + "ia.assigned_at, ia.unassigned_at, ia.notes, "
                + "u_asg.full_name AS assignee_name, u_by.full_name AS assigned_by_name "
                + "FROM issue_assignments ia "
                + "JOIN users u_asg ON u_asg.id = ia.assignee_id "
                + "JOIN users u_by ON u_by.id = ia.assigned_by "
                + "WHERE ia.issue_id = ? "
                + "ORDER BY ia.assigned_at DESC, ia.id DESC";
        List<IssueAssignment> list = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, issueId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    IssueAssignment ia = new IssueAssignment();
                    ia.setId(rs.getLong("id"));
                    ia.setIssueId(rs.getLong("issue_id"));
                    ia.setAssigneeId(rs.getLong("assignee_id"));
                    ia.setAssignedBy(rs.getLong("assigned_by"));
                    ia.setAssignedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("assigned_at")));
                    ia.setUnassignedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("unassigned_at")));
                    ia.setNotes(rs.getString("notes"));
                    ia.setAssigneeName(rs.getString("assignee_name"));
                    ia.setAssignedByName(rs.getString("assigned_by_name"));
                    list.add(ia);
                }
            }
            return list;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Listing issue assignments", ex);
        }
    }
}
