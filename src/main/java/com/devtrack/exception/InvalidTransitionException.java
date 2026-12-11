package com.devtrack.exception;

/**
 * Thrown when an issue status transition violates the allowed workflow rules.
 */
public class InvalidTransitionException extends DevTrackException {

    public InvalidTransitionException(String message) {
        super(message);
    }
}
