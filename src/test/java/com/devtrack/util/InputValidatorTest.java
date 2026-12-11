package com.devtrack.util;

import com.devtrack.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class InputValidatorTest {

    @Test
    void validateUsernameAcceptsValidAndRejectsInvalid() {
        assertEquals("dev_user.1", InputValidator.validateUsername("  dev_user.1  "));
        assertThrows(ValidationException.class, () -> InputValidator.validateUsername("ab"));
        assertThrows(ValidationException.class, () -> InputValidator.validateUsername("bad user!"));
    }

    @Test
    void validateEmailNormalizesAndValidatesFormat() {
        assertEquals("alice@example.com", InputValidator.validateEmail("  Alice@Example.COM "));
        assertThrows(ValidationException.class, () -> InputValidator.validateEmail("invalid-email"));
        assertThrows(ValidationException.class, () -> InputValidator.validateEmail(""));
    }

    @Test
    void validateProjectKeyUppercasesAndEnforcesPattern() {
        assertEquals("DEV01", InputValidator.validateProjectKey("dev01"));
        assertThrows(ValidationException.class, () -> InputValidator.validateProjectKey("1DEV"));
        assertThrows(ValidationException.class, () -> InputValidator.validateProjectKey("A"));
    }

    @Test
    void validateDateRangeRejectsEndBeforeStart() {
        LocalDate start = LocalDate.of(2026, 5, 10);
        assertDoesNotThrow(() -> InputValidator.validateDateRange(start, LocalDate.of(2026, 5, 20), "Start", "End"));
        assertThrows(ValidationException.class,
                () -> InputValidator.validateDateRange(start, LocalDate.of(2026, 5, 1), "Start", "End"));
    }

    @Test
    void passwordHasherHashesAndVerifiesWithBCrypt() {
        String hash = PasswordHasher.hash("StrongPass123!");
        assertTrue(PasswordHasher.matches("StrongPass123!", hash));
        assertFalse(PasswordHasher.matches("WrongPass123!", hash));
        assertThrows(ValidationException.class, () -> PasswordHasher.hash("short"));
    }
}
