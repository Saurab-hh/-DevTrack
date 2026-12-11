package com.devtrack.controller;

import com.devtrack.model.User;
import com.devtrack.model.enums.Role;
import com.devtrack.service.AuthService;
import com.devtrack.service.UserService;

/**
 * Controller handling login, logout, session state, and first-time admin bootstrap.
 */
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    public AuthController(AuthService authService, UserService userService) {
        this.authService = authService;
        this.userService = userService;
    }

    public User login(String username, String password) {
        return authService.login(username, password);
    }

    public void logout() {
        authService.logout();
    }

    public User getCurrentUser() {
        return authService.getCurrentUser();
    }

    public boolean hasAnyUsers() {
        return userService.hasAnyUsers();
    }

    public User createInitialAdmin(String username, String email, String fullName, String password) {
        return userService.createUser(null, username, email, fullName, password, Role.ADMIN);
    }
}
