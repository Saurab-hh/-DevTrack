package com.devtrack.config;

import com.devtrack.exception.DatabaseException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Central JDBC connection and transaction manager for MySQL 8.
 */
public class ConnectionManager {

    private static final Logger LOGGER = Logger.getLogger(ConnectionManager.class.getName());
    private final DatabaseConfig config;

    @FunctionalInterface
    public interface SqlWork<T> {
        T execute(Connection connection) throws SQLException;
    }

    @FunctionalInterface
    public interface SqlVoidWork {
        void execute(Connection connection) throws SQLException;
    }

    public ConnectionManager(DatabaseConfig config) {
        this.config = config;
    }

    public static ConnectionManager fromDefaultConfig() {
        return new ConnectionManager(DatabaseConfig.load());
    }

    /**
     * Opens a new JDBC connection with friendly diagnostics on failure.
     */
    public Connection getConnection() {
        try {
            return DriverManager.getConnection(config.getUrl(), config.getUsername(), config.getPassword());
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database connection failed", ex);
            throw new DatabaseException(buildFriendlyConnectionMessage(ex), ex);
        }
    }

    /**
     * Verifies database connectivity at startup.
     */
    public void verifyConnectivity() {
        try (Connection conn = getConnection()) {
            if (!conn.isValid(3)) {
                throw new DatabaseException("Database connection is not valid.");
            }
        } catch (SQLException ex) {
            throw new DatabaseException(buildFriendlyConnectionMessage(ex), ex);
        }
    }

    /**
     * Executes work inside a single atomic JDBC transaction with automatic rollback on error.
     */
    public <T> T executeInTransaction(SqlWork<T> work) {
        try (Connection conn = getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T result = work.execute(conn);
                conn.commit();
                return result;
            } catch (RuntimeException | SQLException ex) {
                rollbackQuietly(conn);
                if (ex instanceof RuntimeException runtimeEx) {
                    throw runtimeEx;
                }
                throw new DatabaseException("Transaction failed: " + ex.getMessage(), ex);
            } finally {
                restoreAutoCommitQuietly(conn, previousAutoCommit);
            }
        } catch (SQLException ex) {
            throw new DatabaseException("Failed to close transactional connection.", ex);
        }
    }

    /**
     * Executes void work inside an atomic JDBC transaction.
     */
    public void executeInTransactionVoid(SqlVoidWork work) {
        executeInTransaction(conn -> {
            work.execute(conn);
            return null;
        });
    }

    private void rollbackQuietly(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException rollbackEx) {
            LOGGER.log(Level.WARNING, "Failed to rollback transaction", rollbackEx);
        }
    }

    private void restoreAutoCommitQuietly(Connection conn, boolean autoCommit) {
        try {
            conn.setAutoCommit(autoCommit);
        } catch (SQLException ex) {
            LOGGER.log(Level.FINE, "Failed to restore autoCommit", ex);
        }
    }

    private String buildFriendlyConnectionMessage(SQLException ex) {
        String sqlState = ex.getSQLState();
        if ("28000".equals(sqlState)) {
            return "MySQL authentication failed. Check db.username and db.password in db.properties.";
        }
        if ("42000".equals(sqlState)) {
            return "MySQL database schema not found or insufficient privileges. Run sql/schema.sql first.";
        }
        if ("08S01".equals(sqlState) || "08001".equals(sqlState)) {
            return "Cannot reach MySQL server. Ensure MySQL 8 is running and db.url is accurate.";
        }
        return "Database error: " + ex.getMessage();
    }
}
