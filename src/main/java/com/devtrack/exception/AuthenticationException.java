package com.devtrack.exception;

/**
 * Thrown when login credentials are invalid or user account is inactive.
 */
public class AuthenticationException extends DevTrackException {

    public AuthenticationException(String message) {
        super(message);
    }
}
