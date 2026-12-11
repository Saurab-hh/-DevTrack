package com.devtrack.util;

import com.devtrack.exception.ValidationException;

import java.time.LocalDate;
import java.util.regex.Pattern;

/**
 * Centralized input validation helpers enforcing clean format and business constraints.
 */
public final class InputValidator {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9._-]{3,50}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PROJECT_KEY_PATTERN = Pattern.compile("^[A-Z][A-Z0-9]{1,15}$");

    private InputValidator() {
    }

    public static String requireNonBlank(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldName + " is required.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ValidationException(fieldName + " must not exceed " + maxLength + " characters.");
        }
        return trimmed;
    }

    public static String validateUsername(String username) {
        String trimmed = requireNonBlank(username, "Username", 50);
        if (!USERNAME_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException(
                    "Username must be 3-50 characters and contain only letters, numbers, '.', '_', or '-'."
            );
        }
        return trimmed;
    }

    public static String validateEmail(String email) {
        String trimmed = requireNonBlank(email, "Email", 120);
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException("Please provide a valid email address.");
        }
        return trimmed.toLowerCase();
    }

    public static String validateProjectKey(String key) {
        String trimmed = requireNonBlank(key, "Project key", 16).toUpperCase();
        if (!PROJECT_KEY_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException(
                    "Project key must be 2-16 uppercase alphanumeric characters starting with a letter (e.g., DEV)."
            );
        }
        return trimmed;
    }

    public static void validateDateRange(LocalDate start, LocalDate end, String startLabel, String endLabel) {
        if (start == null) {
            throw new ValidationException(startLabel + " is required.");
        }
        if (end != null && end.isBefore(start)) {
            throw new ValidationException(endLabel + " cannot be earlier than " + startLabel + ".");
        }
    }

    public static <T> T requireNonNull(T value, String fieldName) {
        if (value == null) {
            throw new ValidationException(fieldName + " is required.");
        }
        return value;
    }
}
