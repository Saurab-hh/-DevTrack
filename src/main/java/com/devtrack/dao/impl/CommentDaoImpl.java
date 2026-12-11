package com.devtrack.dao.impl;

import com.devtrack.config.ConnectionManager;
import com.devtrack.dao.CommentDao;
import com.devtrack.model.Comment;
import com.devtrack.model.enums.Role;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC implementation of {@link CommentDao}.
 */
public class CommentDaoImpl implements CommentDao {

    private final ConnectionManager connectionManager;

    public CommentDaoImpl(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public Comment create(Connection conn, Comment comment) {
        String sql = "INSERT INTO comments (issue_id, author_id, body) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, comment.getIssueId());
            ps.setLong(2, comment.getAuthorId());
            ps.setString(3, comment.getBody());
            ps.executeUpdate();

            comment.setId(JdbcHelper.extractGeneratedId(ps));
            return comment;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Adding comment", ex);
        }
    }

    @Override
    public List<Comment> findByIssueId(long issueId) {
        String sql = "SELECT c.id, c.issue_id, c.author_id, c.body, c.created_at, c.updated_at, "
                + "u.full_name AS author_name, u.role AS author_role "
                + "FROM comments c "
                + "JOIN users u ON u.id = c.author_id "
                + "WHERE c.issue_id = ? "
                + "ORDER BY c.created_at ASC, c.id ASC";
        List<Comment> comments = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, issueId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Comment c = new Comment();
                    c.setId(rs.getLong("id"));
                    c.setIssueId(rs.getLong("issue_id"));
                    c.setAuthorId(rs.getLong("author_id"));
                    c.setBody(rs.getString("body"));
                    c.setCreatedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("created_at")));
                    c.setUpdatedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("updated_at")));
                    c.setAuthorName(rs.getString("author_name"));
                    c.setAuthorRole(Role.valueOf(rs.getString("author_role")));
                    comments.add(c);
                }
            }
            return comments;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Listing comments", ex);
        }
    }
}
