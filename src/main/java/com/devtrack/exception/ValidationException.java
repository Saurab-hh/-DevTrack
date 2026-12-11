package com.devtrack.exception;

/**
 * Thrown when user-supplied input fails business or format validation.
 */
public class ValidationException extends DevTrackException {

    public ValidationException(String message) {
        super(message);
    }
}
