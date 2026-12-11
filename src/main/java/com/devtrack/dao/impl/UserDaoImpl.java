package com.devtrack.dao.impl;

import com.devtrack.config.ConnectionManager;
import com.devtrack.dao.UserDao;
import com.devtrack.model.User;
import com.devtrack.model.enums.Role;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link UserDao}.
 */
public class UserDaoImpl implements UserDao {

    private static final String BASE_SELECT =
            "SELECT id, username, email, full_name, password_hash, role, is_active, created_at, updated_at FROM users ";

    private final ConnectionManager connectionManager;

    public UserDaoImpl(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    @Override
    public User create(User user) {
        String sql = "INSERT INTO users (username, email, full_name, password_hash, role, is_active) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getFullName());
            ps.setString(4, user.getPasswordHash());
            ps.setString(5, user.getRole().name());
            ps.setBoolean(6, user.isActive());
            ps.executeUpdate();

            long id = JdbcHelper.extractGeneratedId(ps);
            return findById(id).orElse(user);
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Creating user", ex);
        }
    }

    @Override
    public Optional<User> findById(long id) {
        return findSingle(BASE_SELECT + "WHERE id = ?", ps -> ps.setLong(1, id));
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return findSingle(BASE_SELECT + "WHERE username = ?", ps -> ps.setString(1, username));
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return findSingle(BASE_SELECT + "WHERE email = ?", ps -> ps.setString(1, email));
    }

    @Override
    public List<User> findAll() {
        return findList(BASE_SELECT + "ORDER BY full_name ASC", ps -> { });
    }

    @Override
    public List<User> findActiveByRole(Role role) {
        return findList(
                BASE_SELECT + "WHERE role = ? AND is_active = TRUE ORDER BY full_name ASC",
                ps -> ps.setString(1, role.name())
        );
    }

    @Override
    public boolean update(User user) {
        String sql = "UPDATE users SET email = ?, full_name = ?, role = ?, is_active = ? WHERE id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getEmail());
            ps.setString(2, user.getFullName());
            ps.setString(3, user.getRole().name());
            ps.setBoolean(4, user.isActive());
            ps.setLong(5, user.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Updating user", ex);
        }
    }

    @Override
    public boolean updateActiveStatus(long userId, boolean active) {
        String sql = "UPDATE users SET is_active = ? WHERE id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Updating user active status", ex);
        }
    }

    @Override
    public long countUsers() {
        String sql = "SELECT COUNT(*) FROM users";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Counting users", ex);
        }
    }

    @FunctionalInterface
    private interface StatementBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private Optional<User> findSingle(String sql, StatementBinder binder) {
        List<User> list = findList(sql, binder);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    private List<User> findList(String sql, StatementBinder binder) {
        List<User> users = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    users.add(mapRow(rs));
                }
            }
            return users;
        } catch (SQLException ex) {
            throw JdbcHelper.translateException("Querying users", ex);
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setUsername(rs.getString("username"));
        user.setEmail(rs.getString("email"));
        user.setFullName(rs.getString("full_name"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setRole(Role.valueOf(rs.getString("role")));
        user.setActive(rs.getBoolean("is_active"));
        user.setCreatedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("created_at")));
        user.setUpdatedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("updated_at")));
        return user;
    }
}
