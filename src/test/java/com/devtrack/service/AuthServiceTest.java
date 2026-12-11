package com.devtrack.service;

import com.devtrack.exception.AuthenticationException;
import com.devtrack.exception.AuthorizationException;
import com.devtrack.model.User;
import com.devtrack.model.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {

    private InMemoryTestHarness harness;
    private User admin;

    @BeforeEach
    void setUp() {
        harness = new InMemoryTestHarness();
        admin = harness.userService.createUser(
                null, "admin", "admin@devtrack.io", "Admin Manager", "AdminPass123!", Role.ADMIN);
    }

    @Test
    void loginSucceedsWithValidPasswordAndPopulatesSession() {
        User loggedIn = harness.authService.login("admin", "AdminPass123!");
        assertEquals(admin.getId(), loggedIn.getId());
        assertTrue(harness.authService.isLoggedIn());

        harness.authService.logout();
        assertFalse(harness.authService.isLoggedIn());
    }

    @Test
    void loginFailsWithWrongPassword() {
        assertThrows(AuthenticationException.class,
                () -> harness.authService.login("admin", "WrongPassword!"));
    }

    @Test
    void loginFailsForInactiveUser() {
        User dev = harness.userService.createUser(
                admin, "dev1", "dev1@devtrack.io", "Dev One", "DevPass123!", Role.DEVELOPER);
        harness.userService.updateUser(admin, dev.getId(), dev.getEmail(), dev.getFullName(), Role.DEVELOPER, false);

        assertThrows(AuthenticationException.class,
                () -> harness.authService.login("dev1", "DevPass123!"));
    }

    @Test
    void nonAdminCannotCreateUsers() {
        User tester = harness.userService.createUser(
                admin, "tester1", "tester@devtrack.io", "QA Tester", "TestPass123!", Role.TESTER);

        assertThrows(AuthorizationException.class, () -> harness.userService.createUser(
                tester, "dev2", "dev2@devtrack.io", "Dev Two", "DevPass123!", Role.DEVELOPER));
    }
}
