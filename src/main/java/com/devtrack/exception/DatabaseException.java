package com.devtrack.exception;

/**
 * Thrown when database configuration, connectivity, or SQL execution fails.
 */
public class DatabaseException extends DevTrackException {

    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
