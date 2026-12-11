package com.devtrack.util;

import com.devtrack.exception.ValidationException;
import org.mindrot.jbcrypt.BCrypt;

/**
 * BCrypt password hashing and verification utility.
 */
public final class PasswordHasher {

    private static final int WORK_FACTOR = 12;

    private PasswordHasher() {
    }

    public static String hash(String plainPassword) {
        if (plainPassword == null || plainPassword.length() < 8) {
            throw new ValidationException("Password must be at least 8 characters long.");
        }
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(WORK_FACTOR));
    }

    public static boolean matches(String plainPassword, String storedHash) {
        if (plainPassword == null || storedHash == null || storedHash.isBlank()) {
            return false;
        }
        try {
            return BCrypt.checkpw(plainPassword, storedHash);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
