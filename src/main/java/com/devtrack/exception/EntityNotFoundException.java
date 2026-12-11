package com.devtrack.exception;

/**
 * Thrown when a requested entity (user, project, issue) cannot be found.
 */
public class EntityNotFoundException extends DevTrackException {

    public EntityNotFoundException(String message) {
        super(message);
    }
}
