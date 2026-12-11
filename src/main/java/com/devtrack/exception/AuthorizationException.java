package com.devtrack.exception;

/**
 * Thrown when the current user lacks permission to perform an operation.
 */
public class AuthorizationException extends DevTrackException {

    public AuthorizationException(String message) {
        super(message);
    }
}
