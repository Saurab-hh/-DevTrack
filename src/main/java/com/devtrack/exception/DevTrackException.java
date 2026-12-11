package com.devtrack.exception;

/**
 * Base runtime exception for all application-specific DevTrack errors.
 */
public class DevTrackException extends RuntimeException {

    public DevTrackException(String message) {
        super(message);
    }

    public DevTrackException(String message, Throwable cause) {
        super(message, cause);
    }
}
