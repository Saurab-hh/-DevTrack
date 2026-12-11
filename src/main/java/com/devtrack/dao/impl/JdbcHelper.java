package com.devtrack.dao.impl;

import com.devtrack.exception.DatabaseException;
import com.devtrack.exception.ValidationException;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Shared JDBC mapping and error translation utilities for DAO implementations.
 */
final class JdbcHelper {

    private JdbcHelper() {
    }

    static LocalDateTime toLocalDateTime(Timestamp ts) {
        return ts != null ? ts.toLocalDateTime() : null;
    }

    static Timestamp toTimestamp(LocalDateTime dt) {
        return dt != null ? Timestamp.valueOf(dt) : null;
    }

    static LocalDate toLocalDate(Date date) {
        return date != null ? date.toLocalDate() : null;
    }

    static Date toDate(LocalDate date) {
        return date != null ? Date.valueOf(date) : null;
    }

    static Long getNullableLong(ResultSet rs, String column) throws SQLException {
        long val = rs.getLong(column);
        return rs.wasNull() ? null : val;
    }

    static long extractGeneratedId(PreparedStatement ps) throws SQLException {
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (keys.next()) {
                return keys.getLong(1);
            }
            throw new DatabaseException("Insert succeeded but no generated key was returned.");
        }
    }

    static RuntimeException translateException(String operation, SQLException ex) {
        int errorCode = ex.getErrorCode();
        if (errorCode == 1062) {
            return new ValidationException("Duplicate record: a value that must be unique already exists.");
        }
        if (errorCode == 1451) {
            return new ValidationException("Cannot delete record because other records still reference it.");
        }
        if (errorCode == 1452) {
            return new ValidationException("Referenced record does not exist.");
        }
        return new DatabaseException(operation + " failed: " + ex.getMessage(), ex);
    }
}
