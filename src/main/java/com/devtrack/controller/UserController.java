package com.devtrack.controller;

import com.devtrack.model.User;
import com.devtrack.model.enums.Role;
import com.devtrack.service.AuthService;
import com.devtrack.service.UserService;

import java.util.List;

/**
 * Controller for team member and user account operations.
 */
public class UserController {

    private final AuthService authService;
    private final UserService userService;

    public UserController(AuthService authService, UserService userService) {
        this.authService = authService;
        this.userService = userService;
    }

    public List<User> getAllUsers() {
        return userService.getAllUsers(authService.getCurrentUser());
    }

    public List<User> getActiveDevelopers() {
        return userService.getActiveDevelopers(authService.getCurrentUser());
    }

    public User createUser(String username, String email, String fullName, String password, Role role) {
        return userService.createUser(authService.getCurrentUser(), username, email, fullName, password, role);
    }

    public User updateUser(long userId, String email, String fullName, Role role, boolean active) {
        return userService.updateUser(authService.getCurrentUser(), userId, email, fullName, role, active);
    }
}
